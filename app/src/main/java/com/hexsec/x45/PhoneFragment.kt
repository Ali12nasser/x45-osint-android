package com.hexsec.x45

import android.graphics.Typeface
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import com.hexsec.x45.databinding.FragmentPhoneBinding

class PhoneFragment : Fragment(), LangAware {

    private var _binding: FragmentPhoneBinding? = null
    private val b get() = _binding!!
    private var lastResults: List<OsintEngine.PhoneCandidate> = emptyList()

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentPhoneBinding.inflate(inflater, container, false)
        return b.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        b.btnPhonePaste.setOnClickListener {
            val clip = ReportUtils.pasteFromClipboard(requireContext())
            if (!clip.isNullOrBlank()) {
                b.etPhoneText.setText(clip)
            } else {
                Toast.makeText(
                    requireContext(),
                    AppLang.t("Clipboard is empty", "الحافظة فارغة"),
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
        b.btnPhoneClear.setOnClickListener {
            b.etPhoneText.text.clear()
            b.layoutPhoneResult.visibility = View.GONE
            lastResults = emptyList()
        }
        b.btnAnalyzePhone.setOnClickListener { analyze() }

        b.btnPhoneCopy.setOnClickListener {
            if (lastResults.isNotEmpty()) {
                ReportUtils.copyToClipboard(
                    requireContext(),
                    "Phone Report",
                    OsintEngine.formatPhoneReport(lastResults)
                )
            }
        }
        b.btnPhoneSave.setOnClickListener {
            if (lastResults.isNotEmpty()) {
                ReportUtils.saveReportTxt(
                    requireContext(),
                    OsintEngine.formatPhoneReport(lastResults),
                    "phones"
                )
            }
        }
        b.btnPhoneShare.setOnClickListener {
            if (lastResults.isNotEmpty()) {
                ReportUtils.shareReportTxt(
                    requireContext(),
                    OsintEngine.formatPhoneReport(lastResults),
                    "phones"
                )
            }
        }

        applyLanguage()
    }

    private fun analyze() {
        val text = b.etPhoneText.text.toString()
        if (text.isBlank()) {
            Toast.makeText(
                requireContext(),
                AppLang.t("No text provided", "يرجى لصق نص أولاً"),
                Toast.LENGTH_SHORT
            ).show()
            return
        }

        val results = OsintEngine.analyzePhones(text)
        if (results.isEmpty()) {
            b.layoutPhoneResult.visibility = View.GONE
            lastResults = emptyList()
            Toast.makeText(
                requireContext(),
                AppLang.t("No phone numbers found", "لم يتم العثور على أرقام هواتف"),
                Toast.LENGTH_SHORT
            ).show()
            return
        }

        lastResults = results
        renderResults(results)
    }

    private fun renderResults(results: List<OsintEngine.PhoneCandidate>) {
        val binding = _binding ?: return
        val ctx = requireContext()
        binding.layoutPhoneResult.visibility = View.VISIBLE
        binding.tvPhoneCount.text = AppLang.t(
            "Found ${results.size} unique candidate number(s):",
            "تم العثور على ${results.size} رقم فريد:"
        )
        binding.containerPhones.removeAllViews()

        results.forEach { c ->
            val card = LinearLayout(ctx).apply {
                orientation = LinearLayout.VERTICAL
                setBackgroundResource(R.drawable.bg_input)
                setPadding(24, 18, 24, 18)
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { bottomMargin = 12 }
                isClickable = true
                isFocusable = true
                setOnClickListener {
                    ReportUtils.copyToClipboard(ctx, "Phone", c.raw)
                }
            }

            val tvRaw = TextView(ctx).apply {
                text = c.raw
                textSize = 15f
                typeface = Typeface.MONOSPACE
                setTypeface(typeface, Typeface.BOLD)
                setTextColor(ContextCompat.getColor(ctx, R.color.gold))
            }

            val hintLocalized = when {
                c.raw.startsWith("+") -> AppLang.t("  [international format]", "  [صيغة دولية]")
                c.digits.length == 10 -> AppLang.t("  [10-digit, possibly local]", "  [10 أرقام، غالباً محلي]")
                else -> ""
            }
            val tvMeta = TextView(ctx).apply {
                text = "digits=${c.digits}$hintLocalized"
                textSize = 11f
                typeface = Typeface.MONOSPACE
                setTextColor(ContextCompat.getColor(ctx, R.color.text_secondary))
                setPadding(0, 6, 0, 0)
            }

            card.addView(tvRaw)
            card.addView(tvMeta)
            binding.containerPhones.addView(card)
        }
    }

    override fun applyLanguage() {
        val binding = _binding ?: return
        binding.tvPhoneTitle.text = AppLang.t("Phone Analyzer", "محلل أرقام الهواتف")
        binding.tvPhoneDesc.text = AppLang.t(
            "Extract & deduplicate E.164-style phone numbers from any text",
            "استخراج وإزالة تكرار أرقام الهواتف بصيغة E.164 من أي نص"
        )
        binding.etPhoneText.hint = AppLang.t(
            "Paste text containing phone numbers...",
            "الصق النص الذي يحتوي على أرقام هواتف..."
        )
        binding.btnPhonePaste.text = AppLang.t("Paste", "لصق")
        binding.btnPhoneClear.text = AppLang.t("Clear", "مسح")
        binding.btnAnalyzePhone.text = AppLang.t("Extract", "استخراج")
        binding.tvPhoneNote.text = AppLang.t(
            "Note: numbers are candidates only. Verify before use. Tap a number to copy.",
            "ملاحظة: الأرقام مرشحة فقط. تحقق منها قبل الاستخدام. اضغط على الرقم لنسخه."
        )
        binding.btnPhoneCopy.text = AppLang.t("Copy", "نسخ")
        binding.btnPhoneSave.text = AppLang.t("Save", "حفظ")
        binding.btnPhoneShare.text = AppLang.t("Share", "مشاركة")
        if (lastResults.isNotEmpty()) renderResults(lastResults)
    }

    override fun onDestroyView() {
        _binding = null
        super.onDestroyView()
    }
}
