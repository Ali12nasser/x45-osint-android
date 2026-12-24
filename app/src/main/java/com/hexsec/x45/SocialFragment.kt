package com.hexsec.x45

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.hexsec.x45.OsintEngine.CheckStatus
import com.hexsec.x45.OsintEngine.SocialResult
import com.hexsec.x45.databinding.FragmentSocialBinding
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.random.Random

interface LangAware {
    fun applyLanguage()
}

class SocialFragment : Fragment(), LangAware {

    private var _binding: FragmentSocialBinding? = null
    private val b get() = _binding!!

    private lateinit var adapter: SocialResultAdapter
    private val allResults = mutableListOf<SocialResult>()
    private var scanJob: Job? = null
    private var lastUsername: String = ""
    private var currentFilter: CheckStatus? = null

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentSocialBinding.inflate(inflater, container, false)
        return b.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        adapter = SocialResultAdapter(
            onCopyUrl = { ReportUtils.copyToClipboard(requireContext(), it.platform, it.url) },
            onOpenUrl = { ReportUtils.openUrl(requireContext(), it.url) }
        )
        b.rvSocialResults.layoutManager = LinearLayoutManager(requireContext())
        b.rvSocialResults.adapter = adapter

        b.btnScanSocial.setOnClickListener {
            if (scanJob?.isActive == true) {
                stopScan()
            } else {
                startScan()
            }
        }

        b.etUsername.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                if (scanJob?.isActive != true) startScan()
                true
            } else false
        }

        b.chipGroupFilter.setOnCheckedStateChangeListener { _, checkedIds ->
            currentFilter = when (checkedIds.firstOrNull()) {
                R.id.chipFound -> CheckStatus.FOUND
                R.id.chipUncertain -> CheckStatus.UNCERTAIN
                R.id.chipNotFound -> CheckStatus.NOT_FOUND
                R.id.chipError -> CheckStatus.ERROR
                else -> null
            }
            renderFiltered()
        }

        b.btnSocialSave.setOnClickListener {
            if (allResults.isEmpty()) return@setOnClickListener
            val report = OsintEngine.formatSocialReport(lastUsername, allResults)
            ReportUtils.saveReportTxt(requireContext(), report, "social")
        }

        b.btnSocialShare.setOnClickListener {
            if (allResults.isEmpty()) return@setOnClickListener
            val report = OsintEngine.formatSocialReport(lastUsername, allResults)
            ReportUtils.shareReportTxt(requireContext(), report, "social")
        }

        applyLanguage()
    }

    private fun startScan() {
        val username = b.etUsername.text.toString().trim()
        if (!OsintEngine.USERNAME_REGEX.matches(username)) {
            Toast.makeText(
                requireContext(),
                AppLang.t(
                    "Invalid username (letters, numbers, . _ - only)",
                    "اسم مستخدم غير صالح (أحرف، أرقام، . _ - فقط)"
                ),
                Toast.LENGTH_SHORT
            ).show()
            return
        }

        hideKeyboard()
        lastUsername = username
        allResults.clear()
        adapter.submitList(emptyList())
        updateCounters()

        val total = OsintEngine.PLATFORMS.size
        b.progressSocial.max = total
        b.progressSocial.progress = 0
        b.progressSocial.visibility = View.VISIBLE
        b.layoutSummary.visibility = View.VISIBLE
        b.layoutSocialActions.visibility = View.VISIBLE
        b.tvScanProgressText.text = "0 / $total"
        b.btnScanSocial.text = AppLang.t("Stop", "إيقاف")
        b.btnScanSocial.setBackgroundColor(ContextCompat.getColor(requireContext(), R.color.status_error))
        b.btnScanSocial.setTextColor(ContextCompat.getColor(requireContext(), R.color.text_primary))

        val sessionUa = OsintEngine.randUa()
        val useDelay = b.swPoliteDelay.isChecked

        scanJob = viewLifecycleOwner.lifecycleScope.launch {
            OsintEngine.PLATFORMS.forEachIndexed { idx, platform ->
                val result = withContext(Dispatchers.IO) {
                    OsintEngine.checkPlatform(platform, username, sessionUa)
                }
                if (_binding == null) return@launch
                allResults.add(result)
                updateCounters()
                renderFiltered()
                val done = idx + 1
                b.progressSocial.progress = done
                b.tvScanProgressText.text = "$done / $total"
                if (useDelay && done < total) {
                    delay(Random.nextLong(600L, 1400L))
                }
            }
            finishScanUi()
        }
    }

    private fun stopScan() {
        scanJob?.cancel()
        finishScanUi()
        Toast.makeText(
            requireContext(),
            AppLang.t("Scan cancelled", "تم إيقاف الفحص"),
            Toast.LENGTH_SHORT
        ).show()
    }

    private fun finishScanUi() {
        val binding = _binding ?: return
        binding.btnScanSocial.text = AppLang.t("Scan", "فحص")
        binding.btnScanSocial.setBackgroundColor(ContextCompat.getColor(requireContext(), R.color.gold))
        binding.btnScanSocial.setTextColor(ContextCompat.getColor(requireContext(), R.color.bg_root))
    }

    private fun updateCounters() {
        val binding = _binding ?: return
        binding.tvCountFound.text = allResults.count { it.status == CheckStatus.FOUND }.toString()
        binding.tvCountUncertain.text = allResults.count { it.status == CheckStatus.UNCERTAIN }.toString()
        binding.tvCountNotFound.text = allResults.count { it.status == CheckStatus.NOT_FOUND }.toString()
        binding.tvCountError.text = allResults.count { it.status == CheckStatus.ERROR }.toString()
    }

    private fun renderFiltered() {
        val filtered = if (currentFilter == null) allResults.toList()
        else allResults.filter { it.status == currentFilter }
        adapter.submitList(filtered)
    }

    private fun hideKeyboard() {
        val imm = requireContext().getSystemService(InputMethodManager::class.java)
        imm?.hideSoftInputFromWindow(b.etUsername.windowToken, 0)
    }

    override fun applyLanguage() {
        val binding = _binding ?: return
        binding.tvSocialTitle.text = AppLang.t("Social Media Checker", "فحص حسابات التواصل")
        binding.tvSocialDesc.text = AppLang.t(
            "Scan 15 public platforms with rotated User-Agents & 3-state verification",
            "فحص 15 منصة عامة مع تدوير User-Agent والتحقق ثلاثي الحالة"
        )
        binding.etUsername.hint = AppLang.t("username", "اسم المستخدم")
        if (scanJob?.isActive == true) {
            binding.btnScanSocial.text = AppLang.t("Stop", "إيقاف")
        } else {
            binding.btnScanSocial.text = AppLang.t("Scan", "فحص")
        }
        binding.tvPoliteDelay.text = AppLang.t(
            "Polite delay (0.6–1.4s anti rate-limit)",
            "تأخير ذكي (0.6–1.4 ثانية لتجنب الحظر)"
        )
        binding.tvLblFound.text = AppLang.t("Found", "موجود")
        binding.tvLblUncertain.text = AppLang.t("Uncertain", "غير مؤكد")
        binding.tvLblNotFound.text = AppLang.t("Missing", "غير موجود")
        binding.tvLblError.text = AppLang.t("Errors", "أخطاء")
        binding.chipAll.text = AppLang.t("All", "الكل")
        binding.chipFound.text = AppLang.t("Found", "موجود")
        binding.chipUncertain.text = AppLang.t("Uncertain", "غير مؤكد")
        binding.chipNotFound.text = AppLang.t("Missing", "غير موجود")
        binding.chipError.text = AppLang.t("Error", "خطأ")
        adapter.notifyDataSetChanged()
    }

    override fun onDestroyView() {
        scanJob?.cancel()
        _binding = null
        super.onDestroyView()
    }
}
