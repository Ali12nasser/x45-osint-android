package com.hexsec.x45

import android.graphics.Typeface
import android.os.Bundle
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import com.hexsec.x45.databinding.FragmentTextBinding
import java.util.Locale

class TextFragment : Fragment(), LangAware {

    private var _binding: FragmentTextBinding? = null
    private val b get() = _binding!!
    private var lastAnalysis: OsintEngine.TextAnalysis? = null

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentTextBinding.inflate(inflater, container, false)
        return b.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        b.btnTextPaste.setOnClickListener {
            val clip = ReportUtils.pasteFromClipboard(requireContext())
            if (!clip.isNullOrBlank()) {
                b.etTextInput.setText(clip)
            } else {
                Toast.makeText(
                    requireContext(),
                    AppLang.t("Clipboard is empty", "الحافظة فارغة"),
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
        b.btnTextClear.setOnClickListener {
            b.etTextInput.text.clear()
            b.layoutTextResult.visibility = View.GONE
            lastAnalysis = null
        }
        b.btnAnalyzeText.setOnClickListener { analyze() }

        b.btnTextCopy.setOnClickListener {
            lastAnalysis?.let { ReportUtils.copyToClipboard(requireContext(), "Fingerprint Report", it.toReportText()) }
        }
        b.btnTextSave.setOnClickListener {
            lastAnalysis?.let { ReportUtils.saveReportTxt(requireContext(), it.toReportText(), "fingerprint") }
        }
        b.btnTextShare.setOnClickListener {
            lastAnalysis?.let { ReportUtils.shareReportTxt(requireContext(), it.toReportText(), "fingerprint") }
        }

        applyLanguage()
    }

    private fun analyze() {
        val text = b.etTextInput.text.toString().trim()
        if (text.length < 20) {
            Toast.makeText(
                requireContext(),
                AppLang.t("Text too short (min 20 chars)", "النص قصير جداً (20 حرفاً على الأقل)"),
                Toast.LENGTH_SHORT
            ).show()
            return
        }
        val res = OsintEngine.analyzeText(text)
        lastAnalysis = res
        renderAnalysis(res)
    }

    private fun renderAnalysis(res: OsintEngine.TextAnalysis) {
        val binding = _binding ?: return
        binding.layoutTextResult.visibility = View.VISIBLE

        binding.containerTextStats.removeAllViews()
        addStatRow(AppLang.t("Characters", "عدد الأحرف"), res.characters.toString())
        addStatRow(AppLang.t("Words", "إجمالي الكلمات"), res.totalWords.toString())
        addStatRow(AppLang.t("Unique words", "الكلمات الفريدة"), res.uniqueWords.toString())
        addStatRow(
            AppLang.t("Lexical density", "الكثافة المعجمية"),
            String.format(Locale.US, "%.1f%%", res.lexicalDensity)
        )
        addStatRow(AppLang.t("Sentences", "عدد الجمل"), res.sentences.toString())
        addStatRow(
            AppLang.t("Avg words / sent", "متوسط الكلمات / جملة"),
            String.format(Locale.US, "%.1f", res.avgWordsPerSentence)
        )
        addStatRow(
            AppLang.t("Avg word length", "متوسط طول الكلمة"),
            String.format(Locale.US, "%.1f", res.avgWordLength)
        )

        renderBarList(binding.containerTopAll, res.topAll, R.color.accent_cyan)
        renderBarList(binding.containerTopContent, res.topContent, R.color.status_found)
    }

    private fun addStatRow(label: String, value: String) {
        val ctx = requireContext()
        val row = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, 8, 0, 8)
        }
        val tvL = TextView(ctx).apply {
            text = label
            textSize = 13f
            setTextColor(ContextCompat.getColor(ctx, R.color.text_secondary))
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        val tvV = TextView(ctx).apply {
            text = value
            textSize = 13f
            typeface = Typeface.MONOSPACE
            setTypeface(typeface, Typeface.BOLD)
            setTextColor(ContextCompat.getColor(ctx, R.color.gold))
        }
        row.addView(tvL)
        row.addView(tvV)
        b.containerTextStats.addView(row)
    }

    private fun renderBarList(container: LinearLayout, items: List<Pair<String, Int>>, barColorRes: Int) {
        val ctx = requireContext()
        container.removeAllViews()
        if (items.isEmpty()) {
            container.addView(TextView(ctx).apply {
                text = AppLang.t("(none)", "(لا يوجد)")
                textSize = 12f
                setTextColor(ContextCompat.getColor(ctx, R.color.text_dim))
            })
            return
        }
        val maxVal = items.maxOf { it.second }.coerceAtLeast(1)
        val color = ContextCompat.getColor(ctx, barColorRes)

        items.forEach { (word, count) ->
            val row = LinearLayout(ctx).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(0, 6, 0, 6)
            }
            val top = LinearLayout(ctx).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
            }
            val tvWord = TextView(ctx).apply {
                text = word
                textSize = 13f
                typeface = Typeface.MONOSPACE
                setTextColor(ContextCompat.getColor(ctx, R.color.text_primary))
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            }
            val tvCount = TextView(ctx).apply {
                text = count.toString()
                textSize = 12f
                typeface = Typeface.MONOSPACE
                setTextColor(color)
            }
            top.addView(tvWord)
            top.addView(tvCount)

            val bar = ProgressBar(ctx, null, android.R.attr.progressBarStyleHorizontal).apply {
                max = maxVal
                progress = count
                progressTintList = android.content.res.ColorStateList.valueOf(color)
                progressBackgroundTintList = android.content.res.ColorStateList.valueOf(
                    ContextCompat.getColor(ctx, R.color.bg_input)
                )
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, 12
                ).apply { topMargin = 4 }
            }
            row.addView(top)
            row.addView(bar)
            container.addView(row)
        }
    }

    override fun applyLanguage() {
        val binding = _binding ?: return
        binding.tvTextTitle.text = AppLang.t("Linguistic Fingerprint", "البصمة اللغوية للنص")
        binding.tvTextDesc.text = AppLang.t(
            "Lexical density, sentence metrics & stop-word filtered top terms (min 20 chars)",
            "الكثافة المعجمية، إحصاءات الجمل وأكثر الكلمات تكراراً (20 حرفاً فأكثر)"
        )
        binding.etTextInput.hint = AppLang.t(
            "Paste text sample to analyze...",
            "الصق عينة نصية لتحليلها..."
        )
        binding.btnTextPaste.text = AppLang.t("Paste", "لصق")
        binding.btnTextClear.text = AppLang.t("Clear", "مسح")
        binding.btnAnalyzeText.text = AppLang.t("Analyze", "تحليل")
        binding.tvStatsHeader.text = AppLang.t("Statistics", "الإحصائيات")
        binding.tvTopAllHeader.text = AppLang.t("Top 10 Words (All)", "أكثر 10 كلمات (الكل)")
        binding.tvTopContentHeader.text = AppLang.t("Top 10 Content Words", "أكثر 10 كلمات محتوى")
        binding.btnTextCopy.text = AppLang.t("Copy", "نسخ")
        binding.btnTextSave.text = AppLang.t("Save", "حفظ")
        binding.btnTextShare.text = AppLang.t("Share", "مشاركة")
        lastAnalysis?.let { renderAnalysis(it) }
    }

    override fun onDestroyView() {
        _binding = null
        super.onDestroyView()
    }
}
