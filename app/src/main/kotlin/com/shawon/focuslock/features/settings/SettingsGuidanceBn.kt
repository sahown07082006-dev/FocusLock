package com.shawon.focuslock.features.settings

import com.shawon.focuslock.core.guidance.ScreenLearnInfo
import com.shawon.focuslock.core.guidance.TourDefinition
import com.shawon.focuslock.core.guidance.TourId
import com.shawon.focuslock.core.guidance.TourStep

object SettingsGuidanceBn {

    private val main = TourDefinition(
        tourId = TourId.SETTINGS,
        learnInfo = ScreenLearnInfo("সেটিংস", "অনুমতি, আনইনস্টল লক, কঠোর মোড গার্ড, সেশন ডিফল্ট, থিম/ভাষা, লোকাল ব্যাকআপ ও আপডেট নিয়ন্ত্রণের কেন্দ্র।", listOf("প্রতিটি সাব-পেজের উপরেও নিজস্ব (?) ট্যুর ও প্রতিটি অপশনে (ⓘ) তথ্য বাটন আছে।")),
        steps = listOf(
            TourStep("s_prot", "settings_row_PROTECTION", "সুরক্ষা ও অনুমতি", "লাইভ সুরক্ষা স্বাস্থ্য দেখুন, আনইনস্টল লক (1h–15d) চালু করুন, ডিভাইস অ্যাডমিন অন করুন ও ব্যাটারি গাইড পড়ুন।"),
            TourStep("s_strict", "settings_row_STRICT_MODE", "কঠোর মোড গার্ড", "সেশনে জরুরি প্রস্থান লক করুন এবং সেটিংস, নোটিফিকেশন শেড ও পাওয়ার মেনু গার্ড চালু করুন।"),
            TourStep("s_focus", "settings_row_FOCUS", "ফোকাস ডিফল্ট", "ডিফল্ট প্রয়োজনীয় অ্যাপ, শুরুর সময়কাল, দৈনিক লক্ষ্য ও সময় বৃদ্ধির সীমা ঠিক করুন।"),
            TourStep("s_routines", "settings_row_ROUTINES", "রুটিন রিবুট নীতি", "ফোন বন্ধ থাকার কারণে কোনো রুটিন মিস হলে রিস্টার্টের পর কী হবে তা নির্ধারণ করুন।"),
            TourStep("s_app", "settings_row_APPEARANCE", "চেহারা ও ভাষা", "সিস্টেম/English/বাংলা ভাষা পরিবর্তন করুন, ডার্ক-লাইট থিম এবং হ্যাপটিক ও অ্যানিমেশন নিয়ন্ত্রণ করুন।"),
            TourStep("s_priv", "settings_row_PRIVACY_DATA", "গোপনীয়তা ও ব্যাকআপ", "স্থানীয় JSON ব্যাকআপ কপি বা রিস্টোর করুন, অনবোর্ডিং দেখুন বা সব ডেটা মুছুন।"),
            TourStep("s_about", "settings_row_ABOUT", "সম্পর্কে ও আপডেট", "অফলাইন গ্যারান্টি দেখুন, ব্রাউজারে GitHub Releases আপডেট চেক করুন বা স্বাগতম ট্যুর আবার দেখুন।"),
        ),
    )

    private val protection = TourDefinition(
        tourId = TourId.SETTINGS_PROTECTION,
        learnInfo = ScreenLearnInfo("সুরক্ষা সেটিংস", "সব Android অনুমতি স্তর পর্যবেক্ষণ করে এবং সেশনের বাইরেও কাজ করা আনইনস্টল লক পরিচালনা করে।", listOf("যেকোনো অনুমতির পাশে (ⓘ) ট্যাপ করে বিস্তারিত জানুন।", "আনইনস্টল লক চালু হলে সময়ের আগে বন্ধ বা কমানো যায় না—শুধু বাড়ানো যায়।")),
        steps = listOf(
            TourStep("sp_health", "prot_health_card", "সুরক্ষা স্বাস্থ্য ও রিফ্রেশ", "অ্যাক্সেসিবিলিটি, ওভারলে, ইউজেস ও নোটিফিকেশনের অবস্থা দেখায়। সেটিংস বদলানোর পর অবস্থা রিফ্রেশ চাপুন।"),
            TourStep("sp_uninstall", "prot_uninstall_lock", "সময়-নির্ধারিত আনইনস্টল লক", "1h–15d ট্যাপ করে FocusLock-এর App Info, অ্যাক্সেসিবিলিটি, অ্যাডমিন বন্ধ ও লঞ্চার আনইনস্টল স্ক্রিন লক করুন।"),
            TourStep("sp_perms", "prot_permissions_list", "অনুমতি ও ডিভাইস অ্যাডমিন", "প্রতিটি সারি ট্যাপ করে সিস্টেম সেটিংস থেকে অনুমতি দিন বা (ⓘ) ট্যাপ করে সীমাবদ্ধতা জানুন।"),
            TourStep("sp_battery", "prot_battery_guide", "ব্যাটারি নির্ভরযোগ্যতা গাইড", "আপনার ফোনের ব্র্যান্ড অনুযায়ী ব্যাকগ্রাউন্ড কিল ঠেকানোর নির্দেশিকা দেখুন।"),
        ),
    )

    private val strictMode = TourDefinition(
        tourId = TourId.SETTINGS_STRICT_MODE,
        learnInfo = ScreenLearnInfo("কঠোর মোড", "জরুরি প্রস্থান লক করে এবং সক্রিয় সেশনে সেটিংস, শেড ও পাওয়ার মেনু পাহারা দিয়ে সেশনকে আরও দৃঢ় করে।", listOf("কেবল অ্যাক্সেসিবিলিটি মোড নোটিফিকেশন লুকায়, এটি শক্তিশালী ডিটেকশন নয়।", "সক্রিয় লক থাকলে গার্ড কেবল কঠোর করা যায়, কমানো যায় না।")),
        steps = listOf(
            TourStep("ss_banner", "strict_lock_banner", "একমুখী লক সক্রিয়", "সক্রিয় কঠোর সেশন, লক রুটিন বা আনইনস্টল লকের কারণে চালু গার্ড এখন কমানো যাবে না।", onlyIfTargetVisible = true),
            TourStep("ss_exit", "strict_row_exit_and_settings", "প্রস্থান লক ও সেটিংস গার্ড", "জরুরি প্রস্থান লক প্যারাসুট বন্ধ করে। সেটিংস ও আনইনস্টল গার্ড FocusLock-এর ট্যাম্পার পেজ (বা উভয়ই চালু থাকলে পুরো সেটিংস) আটকায়।"),
            TourStep("ss_shade", "strict_row_shade_and_power", "শেড ও পাওয়ার-মেনু গার্ড", "ফোন আনলক অবস্থায় নোটিফিকেশন শেড নামালে বন্ধ করে এবং পাওয়ার মেনু প্রতিহত করে (ডিভাইস অ্যাডমিন থাকলে স্ক্রিন লকসহ)।"),
            TourStep("ss_stealth", "strict_row_stealth_and_fallback", "কেবল অ্যাক্সেসিবিলিটি বনাম ইউজেস ব্যাকআপ", "কেবল অ্যাক্সেসিবিলিটি মোড ফোরগ্রাউন্ড নোটিফিকেশন লুকায়। ইউজেস অ্যাক্সেস ব্যাকআপ কেবল ফোরগ্রাউন্ড সার্ভিস চালু থাকলেই কাজ করে।"),
            TourStep("ss_cool", "strict_row_cooldown", "প্রস্থানের শ্বাস-বিরতি", "কঠোর মোড বন্ধ থাকলে জরুরি প্রস্থান নিশ্চিত করার আগে কত সেকেন্ড (0s–60s) অপেক্ষা করতে হবে তা ঠিক করে।"),
        ),
    )

    private val focus = TourDefinition(
        tourId = TourId.SETTINGS_FOCUS,
        learnInfo = ScreenLearnInfo("ফোকাস ডিফল্ট", "ডিফল্ট প্রয়োজনীয় অ্যাপ, শুরুর সেশন দৈর্ঘ্য, দৈনিক লক্ষ্য এবং সময় বৃদ্ধির সীমা পরিবর্তন করুন।", listOf("চলমান সেশন বা লক রুটিন থাকলে নতুন অ্যাপ যোগ বা সীমা বাড়ানো লক থাকে।")),
        steps = listOf(
            TourStep("sf_ess", "focus_row_essentials", "ডিফল্ট প্রয়োজনীয় অ্যাপ", "ম্যানুয়াল সেশন ও ডিফল্ট রুটিনে খোলা থাকা অ্যাপগুলো বেছে নিন।"),
            TourStep("sf_def", "focus_row_defaults", "ডিফল্ট সময় ও দৈনিক লক্ষ্য", "হোম ডায়ালের শুরুর মিনিট (5m–180m) এবং অগ্রগতি রিংয়ের দৈনিক লক্ষ্য নির্ধারণ করুন।"),
            TourStep("sf_ext", "focus_row_extensions", "দৈনিক সময় বৃদ্ধি", "প্রতিদিন কয়বার +5m বাড়ানো যাবে তা ঠিক করুন। 0 করলে বাড়ানোর বাটন দেখাবে না।"),
        ),
    )

    private val routines = TourDefinition(
        tourId = TourId.SETTINGS_ROUTINES,
        learnInfo = ScreenLearnInfo("রুটিন সেটিংস", "ফোন বন্ধ থাকার কারণে কোনো রুটিন সময় পার হয়ে গেলে রিস্টার্টের পর কী হবে তা নির্ধারণ করে।", listOf("কেবল তখনই প্রযোজ্য যখন রুটিনের সময়সীমা এখনো বাকি থাকে ও অন্য কোনো সেশন না চলে।")),
        steps = listOf(TourStep("sr_missed", "routines_pref_missed", "মিস হওয়া রুটিনের আচরণ", "বাদ দিন অথবা রিস্টার্টের পর বাকি সময়টুকু স্বয়ংক্রিয়ভাবে শুরু করুন বেছে নিন।")),
    )

    private val appearance = TourDefinition(
        tourId = TourId.SETTINGS_APPEARANCE,
        learnInfo = ScreenLearnInfo("চেহারা ও ভাষা", "FocusLock-এর ভাষা, রঙের থিম, হ্যাপটিক স্পর্শ এবং মসৃণ অ্যানিমেশন নিয়ন্ত্রণ করুন।", listOf("ভাষা পরিবর্তন করলে সাথে সাথেই পুরো অ্যাপ, ট্যুর ও ব্লক স্ক্রিন বাংলা বা ইংরেজিতে বদলে যায়।")),
        steps = listOf(
            TourStep("sa_lang", "appearance_language_group", "অ্যাপের ভাষা", "ফোনের সিস্টেম ভাষা অনুসরণ করুন অথবা সরাসরি English বা বাংলা বেছে নিন। টাইমার সংখ্যা সবসময় 0-9 ফরম্যাটেই স্থির থাকবে।"),
            TourStep("sa_theme", "appearance_theme_group", "রঙের থিম", "ডার্ক, লাইট বা সিস্টেম-অনুসারী থিম নির্বাচন করুন।"),
            TourStep("sa_motion", "appearance_motion_group", "হ্যাপটিক ও অ্যানিমেশন", "ডায়ালে হালকা স্পর্শ কম্পন ও স্ক্রিন ট্রানজিশন অ্যানিমেশন চালু বা বন্ধ করুন।"),
        ),
    )

    private val privacy = TourDefinition(
        tourId = TourId.SETTINGS_PRIVACY_DATA,
        learnInfo = ScreenLearnInfo("গোপনীয়তা ও ডেটা", "ক্লাউড ছাড়াই JSON টেক্সট হিসেবে সেটিংস ও রুটিন ব্যাকআপ রাখুন বা লোকাল ডেটা মুছুন।", listOf("FocusLock কখনোই অ্যাকাউন্ট তৈরি করে না বা ইন্টারনেটে ডেটা পাঠায় না।", "লক সক্রিয় থাকলে রিস্টোর করে সুরক্ষা দুর্বল করা বা সব ডেটা মুছা যায় না।")),
        steps = listOf(
            TourStep("spd_backup", "privacy_backup_card", "JSON ব্যাকআপ ও অনবোর্ডিং", "রুটিন ও পছন্দসমূহ ক্লিপবোর্ডে কপি বা রিস্টোর করুন, অথবা অনবোর্ডিং আবার দেখুন।"),
            TourStep("spd_delete", "privacy_delete_btn", "সব স্থানীয় ডেটা মুছুন", "ইতিহাস, রুটিন ও সেটিংস মুছে ফেলে। সেশন বা লক সক্রিয় থাকলে এটি লক থাকে।"),
        ),
    )

    private val about = TourDefinition(
        tourId = TourId.SETTINGS_ABOUT,
        learnInfo = ScreenLearnInfo("সম্পর্কে ও আপডেট", "FocusLock-এর স্থানীয় অফলাইন ব্লকিং তথ্য দেখুন, নতুন রিলিজ চেক করুন বা স্বাগতম ট্যুর চালান।", listOf("ব্যাকগ্রাউন্ডে কোনো ইন্টারনেট ব্যবহৃত হয় না—কেবল আপনি আপডেট যাচাই করলেই ইন্টারনেট ব্যবহৃত হয়।")),
        steps = listOf(
            TourStep("sab_info", "about_info_card", "সংস্করণ ও অফলাইন ব্লকিং", "অ্যাপ সংস্করণ, প্যাকেজ আইডি এবং সব ব্লকিং ও ট্র্যাকিং ফোনে স্থানীয়ভাবে থাকার তথ্য দেখায়।"),
            TourStep("sab_actions", "about_actions_card", "আপডেট যাচাই ও স্বাগতম ট্যুর", "অ্যাপের ভেতর থেকেই GitHub Releases থেকে নতুন স্বাক্ষরিত APK যাচাই ও ডাউনলোড করুন, অথবা 6 ধাপের স্বাগতম ট্যুর আবার দেখুন।"),
        ),
    )

    val all: List<TourDefinition> = listOf(main, protection, strictMode, focus, routines, appearance, privacy, about)
}
