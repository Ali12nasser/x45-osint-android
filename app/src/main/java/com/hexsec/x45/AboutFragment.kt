package com.hexsec.x45

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import com.hexsec.x45.databinding.FragmentAboutBinding

class AboutFragment : Fragment(), LangAware {

    private var _binding: FragmentAboutBinding? = null
    private val b get() = _binding!!

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentAboutBinding.inflate(inflater, container, false)
        return b.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        applyLanguage()
    }

    override fun applyLanguage() {
        val binding = _binding ?: return
        binding.tvAboutSubtitle.text = AppLang.t(
            "Advanced OSINT Framework (Mobile Edition)",
            "إطار العمل المتقدم للاستخبارات مفتوحة المصدر (نسخة أندرويد)"
        )
        binding.tvMetaInfo.text = AppLang.t(
            "Version    : 49.00V\nDeveloper  : YasserX\nTeam       : HexSec\nCommand    : X45",
            "الإصدار    : 49.00V\nالمطور     : YasserX\nالفريق     : HexSec\nالأمر      : X45"
        )
        binding.tvFeaturesHeader.text = AppLang.t("Features", "المميزات")
        binding.tvFeaturesBody.text = AppLang.t(
            "1. Social Media Checker — 15 platforms, rotated UA, delayed requests, uncertain state\n\n" +
                "2. Email Identity Check — validation, DNS IP, disposable detection, MX lookup (DoH)\n\n" +
                "3. Phone Analyzer — stricter E.164-style regex + deduplication\n\n" +
                "4. Linguistic Fingerprint — lexical density, sentence stats, content-word filter\n\n" +
                "5. Export Reports — save as .txt to Downloads or share directly",
            "1. فحص حسابات التواصل — 15 منصة، تدوير User-Agent، تأخير ذكي وحالة غير مؤكد\n\n" +
                "2. فحص هوية البريد — تحقق من الصيغة، IP النطاق، كشف المؤقت وسجلات MX عبر DoH\n\n" +
                "3. محلل الهواتف — استخراج أرقام بصيغة E.164 وإزالة التكرار\n\n" +
                "4. البصمة اللغوية — الكثافة المعجمية، إحصاءات الجمل وتصفية كلمات التوقف\n\n" +
                "5. تصدير التقارير — حفظ كملف .txt في التنزيلات أو المشاركة المباشرة"
        )
        binding.tvImprovementsHeader.text = AppLang.t("Improvements over v48", "التحسينات عن الإصدار v48")
        binding.tvImprovementsBody.text = AppLang.t(
            "• Random User-Agent & polite delays (anti rate-limit)\n" +
                "• 3-state results: FOUND / NOT_FOUND / UNCERTAIN (avoids false positives)\n" +
                "• Safe cancellation & error handling\n" +
                "• Disposable email detection\n" +
                "• MX record lookup via DNS-over-HTTPS\n" +
                "• Stricter phone regex + deduplication\n" +
                "• Richer linguistic analysis (stop-word filtering, sentence metrics)",
            "• تدوير عشوائي لـ User-Agent وتأخير ذكي لتجنب الحظر\n" +
                "• نتائج ثلاثية الحالة: موجود / غير موجود / غير مؤكد\n" +
                "• إلغاء آمن ومعالجة متقدمة للأخطاء\n" +
                "• كشف خدمات البريد المؤقت\n" +
                "• جلب سجلات MX عبر DNS-over-HTTPS بدون Root\n" +
                "• تعبير نمطي أدق للأرقام مع إزالة التكرار\n" +
                "• تحليل لغوي أغنى مع تصفية كلمات التوقف وإحصاءات الجمل"
        )
        binding.tvLegalNotice.text = AppLang.t(
            "Public Data Only • For authorized research & educational use.",
            "بيانات عامة فقط • مخصص للبحث المصرح به والأغراض التعليمية."
        )
    }

    override fun onDestroyView() {
        _binding = null
        super.onDestroyView()
    }
}
