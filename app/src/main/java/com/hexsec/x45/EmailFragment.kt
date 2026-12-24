package com.hexsec.x45

import android.graphics.Typeface
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.hexsec.x45.databinding.FragmentEmailBinding
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class EmailFragment : Fragment(), LangAware {

    private var _binding: FragmentEmailBinding? = null
    private val b get() = _binding!!
    private var lastAnalysis: OsintEngine.EmailAnalysis? = null

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentEmailBinding.inflate(inflater, container, false)
        return b.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        b.btnCheckEmail.setOnClickListener { analyze() }
        b.etEmail.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                analyze()
                true
            } else false
        }

        b.btnEmailCopy.setOnClickListener {
            lastAnalysis?.let { ReportUtils.copyToClipboard(requireContext(), "Email Report", it.toReportText()) }
        }
        b.btnEmailSave.setOnClickListener {
            lastAnalysis?.let { ReportUtils.saveReportTxt(requireContext(), it.toReportText(), "email") }
        }
        b.btnEmailShare.setOnClickListener {
            lastAnalysis?.let { ReportUtils.shareReportTxt(requireContext(), it.toReportText(), "email") }
        }

        applyLanguage()
    }

    private fun analyze() {
        val email = b.etEmail.text.toString().trim().lowercase()
        if (!OsintEngine.EMAIL_REGEX.matches(email)) {
            Toast.makeText(
                requireContext(),
                AppLang.t("Invalid email format", "صيغة بريد إلكتروني غير صالحة"),
                Toast.LENGTH_SHORT
            ).show()
            return
        }

        val imm = requireContext().getSystemService(InputMethodManager::class.java)
        imm?.hideSoftInputFromWindow(b.etEmail.windowToken, 0)

        b.progressEmail.visibility = View.VISIBLE
        b.btnCheckEmail.isEnabled = false

        viewLifecycleOwner.lifecycleScope.launch {
            val result = withContext(Dispatchers.IO) {
                OsintEngine.analyzeEmail(email)
            }
            if (_binding == null) return@launch
            b.progressEmail.visibility = View.GONE
            b.btnCheckEmail.isEnabled = true
            lastAnalysis = result
            renderResult(result)
        }
    }

    private fun renderResult(res: OsintEngine.EmailAnalysis) {
        val binding = _binding ?: return
        val ctx = requireContext()
        binding.layoutEmailResult.visibility = View.VISIBLE

        val (bannerText, bannerFg, bannerBg) = when {
            res.isDisposable -> Triple(
                AppLang.t("[!] Disposable / temporary email domain", "[!] نطاق بريد مؤقت / وهمي"),
                R.color.status_uncertain,
                R.color.status_uncertain_bg
            )
            res.ip != null -> Triple(
                AppLang.t("[+] Domain resolvable → ${res.ip}", "[+] النطاق قابل للتحليل → ${res.ip}"),
                R.color.status_found,
                R.color.status_found_bg
            )
            else -> Triple(
                AppLang.t("[-] Domain not resolvable", "[-] تعذر تحليل النطاق عبر DNS"),
                R.color.status_error,
                R.color.status_error_bg
            )
        }

        binding.tvEmailStatusBanner.text = bannerText
        binding.tvEmailStatusBanner.setTextColor(ContextCompat.getColor(ctx, bannerFg))
        binding.tvEmailStatusBanner.setBackgroundColor(ContextCompat.getColor(ctx, bannerBg))

        binding.containerEmailRows.removeAllViews()
        addRow(AppLang.t("Email", "البريد"), res.email, R.color.text_primary)
        addRow(AppLang.t("Username", "اسم المستخدم"), res.username, R.color.gold)
        addRow(AppLang.t("Domain", "النطاق"), res.domain, R.color.accent_cyan)
        addRow(
            AppLang.t("Domain IP", "عنوان IP"),
            res.ip ?: AppLang.t("Failed (not resolvable)", "فشل التحليل"),
            if (res.ip != null) R.color.status_found else R.color.status_error
        )
        addRow(
            AppLang.t("Disposable", "بريد مؤقت"),
            if (res.isDisposable) AppLang.t("YES (temporary service)", "نعم (خدمة مؤقتة)")
            else AppLang.t("No", "لا"),
            if (res.isDisposable) R.color.status_uncertain else R.color.status_found
        )
        if (res.isMajorProvider) {
            addRow(
                AppLang.t("Provider", "المزود"),
                AppLang.t("Major public provider", "مزود عالمي شهير"),
                R.color.status_found
            )
        }
        val mxValue = if (res.mxRecords.isNotEmpty()) res.mxRecords.joinToString("\n") else res.mxLookupNote
        addRow(AppLang.t("MX Records", "سجلات MX"), mxValue, R.color.text_secondary)
    }

    private fun addRow(label: String, value: String, valueColorRes: Int) {
        val ctx = requireContext()
        val row = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, 12, 0, 12)
        }
        val tvLabel = TextView(ctx).apply {
            text = label
            textSize = 11f
            setTextColor(ContextCompat.getColor(ctx, R.color.text_dim))
        }
        val tvValue = TextView(ctx).apply {
            text = value
            textSize = 13f
            typeface = Typeface.MONOSPACE
            setTextColor(ContextCompat.getColor(ctx, valueColorRes))
            setPadding(0, 4, 0, 0)
            setTextIsSelectable(true)
        }
        val divider = View(ctx).apply {
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 1).apply {
                topMargin = 10
            }
            setBackgroundColor(ContextCompat.getColor(ctx, R.color.border_subtle))
        }
        row.addView(tvLabel)
        row.addView(tvValue)
        row.addView(divider)
        b.containerEmailRows.addView(row)
    }

    override fun applyLanguage() {
        val binding = _binding ?: return
        binding.tvEmailTitle.text = AppLang.t("Email Identity Check", "فحص هوية البريد الإلكتروني")
        binding.tvEmailDesc.text = AppLang.t(
            "Syntax validation, DNS IP, disposable check & MX lookup (DoH)",
            "التحقق من الصيغة، IP النطاق، كشف البريد المؤقت وسجلات MX"
        )
        binding.btnCheckEmail.text = AppLang.t("Analyze Email", "تحليل البريد")
        binding.btnEmailCopy.text = AppLang.t("Copy", "نسخ")
        binding.btnEmailSave.text = AppLang.t("Save", "حفظ")
        binding.btnEmailShare.text = AppLang.t("Share", "مشاركة")
        lastAnalysis?.let { renderResult(it) }
    }

    override fun onDestroyView() {
        _binding = null
        super.onDestroyView()
    }
}
