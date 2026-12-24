package com.hexsec.x45

import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import com.hexsec.x45.databinding.ActivityMainBinding

class MainActivity : AppCompatActivity() {

    private lateinit var b: ActivityMainBinding

    private lateinit var socialFragment: SocialFragment
    private lateinit var emailFragment: EmailFragment
    private lateinit var phoneFragment: PhoneFragment
    private lateinit var textFragment: TextFragment
    private lateinit var aboutFragment: AboutFragment

    private lateinit var allFragments: List<Fragment>
    private lateinit var activeFragment: Fragment

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        AppLang.load(this)
        b = ActivityMainBinding.inflate(layoutInflater)
        setContentView(b.root)

        if (savedInstanceState == null) {
            socialFragment = SocialFragment()
            emailFragment = EmailFragment()
            phoneFragment = PhoneFragment()
            textFragment = TextFragment()
            aboutFragment = AboutFragment()
            allFragments = listOf(socialFragment, emailFragment, phoneFragment, textFragment, aboutFragment)
            val fm = supportFragmentManager.beginTransaction()
            allFragments.forEach { frag ->
                fm.add(R.id.fragmentContainer, frag, frag::class.java.simpleName)
                if (frag !== socialFragment) fm.hide(frag)
            }
            fm.commit()
            activeFragment = socialFragment
        } else {
            socialFragment = supportFragmentManager.findFragmentByTag("SocialFragment") as? SocialFragment ?: SocialFragment()
            emailFragment = supportFragmentManager.findFragmentByTag("EmailFragment") as? EmailFragment ?: EmailFragment()
            phoneFragment = supportFragmentManager.findFragmentByTag("PhoneFragment") as? PhoneFragment ?: PhoneFragment()
            textFragment = supportFragmentManager.findFragmentByTag("TextFragment") as? TextFragment ?: TextFragment()
            aboutFragment = supportFragmentManager.findFragmentByTag("AboutFragment") as? AboutFragment ?: AboutFragment()
            allFragments = listOf(socialFragment, emailFragment, phoneFragment, textFragment, aboutFragment)
            activeFragment = allFragments.firstOrNull { !it.isHidden } ?: socialFragment
        }

        b.bottomNav.setOnItemSelectedListener { item ->
            val target = when (item.itemId) {
                R.id.nav_social -> socialFragment
                R.id.nav_email -> emailFragment
                R.id.nav_phone -> phoneFragment
                R.id.nav_text -> textFragment
                R.id.nav_about -> aboutFragment
                else -> return@setOnItemSelectedListener false
            }
            if (target !== activeFragment) {
                supportFragmentManager.beginTransaction()
                    .hide(activeFragment)
                    .show(target)
                    .commit()
                activeFragment = target
            }
            true
        }

        b.btnLangToggle.setOnClickListener {
            AppLang.toggle(this)
            applyLanguageEverywhere()
        }

        applyLanguageEverywhere()
    }

    private fun applyLanguageEverywhere() {
        b.rootLayout.layoutDirection =
            if (AppLang.isArabic) View.LAYOUT_DIRECTION_RTL else View.LAYOUT_DIRECTION_LTR
        b.btnLangToggle.text = AppLang.t("عربي", "EN")
        b.tvHeaderSubtitle.text = AppLang.t("OSINT v49.00V • HexSec", "استخبارات v49.00V • HexSec")

        val menu = b.bottomNav.menu
        menu.findItem(R.id.nav_social)?.title = AppLang.t("Social", "تواصل")
        menu.findItem(R.id.nav_email)?.title = AppLang.t("Email", "بريد")
        menu.findItem(R.id.nav_phone)?.title = AppLang.t("Phone", "هاتف")
        menu.findItem(R.id.nav_text)?.title = AppLang.t("Text", "نصوص")
        menu.findItem(R.id.nav_about)?.title = AppLang.t("About", "حول")

        allFragments.forEach { frag ->
            if (frag is LangAware && frag.view != null) {
                frag.applyLanguage()
            }
        }
    }
}
