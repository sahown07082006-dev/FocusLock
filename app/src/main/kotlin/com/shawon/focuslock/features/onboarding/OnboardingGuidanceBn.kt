package com.shawon.focuslock.features.onboarding

import com.shawon.focuslock.core.guidance.ScreenLearnInfo
import com.shawon.focuslock.core.guidance.TourDefinition
import com.shawon.focuslock.core.guidance.TourId
import com.shawon.focuslock.core.guidance.TourStep

val IntroGuidanceBn = TourDefinition(
    tourId = TourId.INTRO,
    learnInfo = ScreenLearnInfo(
        title = "FocusLock-এ স্বাগতম",
        purpose = "ফোকাস সেশন, রুটিন, বিশ্লেষণ এবং কমিটমেন্ট লক কীভাবে কাজ করে তার 6 ধাপের সংক্ষিপ্ত পরিচিতি।",
        keyPoints = listOf(
            "সব শনাক্তকরণ ও সেশন ট্র্যাকিং 100% আপনার ফোনেই স্থানীয়ভাবে হয়।",
            "যেকোনো (?) মেনু বা সেটিংস → সম্পর্কে থেকে এই গাইডটি আবার দেখতে পারবেন।",
        ),
    ),
    steps = listOf(
        TourStep("intro_welcome", "intro", "FocusLock-এ স্বাগতম", "FocusLock আপনাকে সময়-নির্ধারিত ফোকাস ব্লক, পুনরাবৃত্তি রুটিন ও স্থানীয় অ্যাপ ব্লকিংয়ের মাধ্যমে মনোযোগ ধরে রাখতে সাহায্য করে—সম্পূর্ণ অফলাইন।"),
        TourStep("intro_home", "intro", "ফোকাস সেশন শুরু করা", "হোম স্ক্রিনে ডায়াল ঘুরিয়ে, প্রিসেট ট্যাপ করে বা রুলার স্লাইড করে 5m–120m (বা টাইমারে ট্যাপ করে 72h পর্যন্ত) বেছে নিয়ে ফোকাস শুরু করুন।"),
        TourStep("intro_essentials", "intro", "প্রয়োজনীয় অ্যাপ খোলা থাকে", "সেশন চলাকালীন কেবল আপনার বাছাই করা প্রয়োজনীয় অ্যাপ, কল, কিবোর্ড, অ্যালার্ম ও ক্যালকুলেটর খোলা থাকবে।"),
        TourStep("intro_routines", "intro", "রুটিন ও রুটিন লক", "রুটিন ট্যাবে সপ্তাহের নির্দিষ্ট দিনে স্বয়ংক্রিয় সেশন সেট করুন এবং চাইলে 6h–15d পর্যন্ত লক করে রাখুন।"),
        TourStep("intro_insights", "intro", "বিশ্লেষণ ও ফোকাস টাওয়ার", "বিশ্লেষণ ট্যাবে 7 ও 14 দিনের ফোকাস চার্ট এবং অগ্রগতি ট্যাবে আপনার ধারা ও ফোকাস টাওয়ার দেখুন।"),
        TourStep("intro_settings", "intro", "কঠোর মোড, আনইনস্টল লক ও সাহায্য", "সেটিংস → সুরক্ষা ও কঠোর মোডে শক্তিশালী গার্ড চালু করুন। যেকোনো স্ক্রিনে ? ট্যাপ করে ট্যুর আর (ⓘ) ট্যাপ করে বিস্তারিত জানুন।"),
    ),
)

val OnboardingGoalGuidanceBn = TourDefinition(
    tourId = TourId.ONBOARDING_GOAL,
    learnInfo = ScreenLearnInfo("মূল ফোকাসের ক্ষেত্র", "আপনার ব্যবহারের ধরন অনুযায়ী শুরুর সেশনের একটি স্বাভাবিক সময়সীমা ঠিক করে দেয়।", listOf("পরে হোম স্ক্রিন থেকে 1 মিনিট থেকে 72 ঘণ্টা পর্যন্ত যেকোনো সময় বেছে নেওয়া যাবে।")),
    steps = listOf(TourStep("og_list", "onboard_goal_list", "শুরুর লক্ষ্য বেছে নিন", "পড়াশোনা, কাজ, বই পড়া, ঘুম, ব্যক্তিগত সময় বা কাস্টম থেকে একটি বেছে নিন। পরে সেটিংস থেকেও বদলাতে পারবেন।")),
)

val OnboardingEssentialsGuidanceBn = TourDefinition(
    tourId = TourId.ONBOARDING_ESSENTIALS,
    learnInfo = ScreenLearnInfo("প্রয়োজনীয় অ্যাপ সেটআপ", "প্রথম সেশন শুরুর আগেই কোন জরুরি অ্যাপগুলো ব্যবহারের অনুমতি থাকবে তা ঠিক করুন।", listOf("কল, ডায়ালার, কিবোর্ড, ঘড়ি, ক্যালকুলেটর ও ফাইল পিকার সবসময় অনুমোদিত থাকে।", "এখন না বেছে নিলেও পরে হোম বা সেটিংস থেকে যোগ করতে পারবেন।")),
    steps = listOf(TourStep("oe_card", "onboard_essentials_card", "প্রয়োজনীয় অ্যাপ বাছাই করুন", "নোটস বা জরুরি যোগাযোগের অ্যাপ অনুমোদিত রাখতে অ্যাপ বেছে নিন ট্যাপ করুন।")),
)

val OnboardingHowGuidanceBn = TourDefinition(
    tourId = TourId.ONBOARDING_HOW_IT_WORKS,
    learnInfo = ScreenLearnInfo("সুরক্ষা যেভাবে কাজ করে", "FocusLock-এর গোপনীয়তা-কেন্দ্রিক ব্লকিং, প্যারাসুট প্রস্থান এবং Android সিস্টেমের সীমাবদ্ধতা বোঝায়।", listOf("কেবল চালু থাকা অ্যাপের প্যাকেজ নাম স্থানীয়ভাবে যাচাই করা হয়।", "Device Owner ছাড়া কোনো সাধারণ অ্যাপ সেফ মোড বা ADB স্থায়ীভাবে আটকাতে পারে না।")),
    steps = listOf(TourStep("oh_card", "onboard_how_card", "গোপনীয়তা ও স্বচ্ছ সীমা", "স্ক্রিনের লেখা না পড়েই স্থানীয়ভাবে ব্লকিং হয়। কঠোর মোড ছাড়া প্যারাসুট টোকেনে নিয়ন্ত্রিত জরুরি প্রস্থান করা যায়।")),
)

val OnboardingPermsGuidanceBn = TourDefinition(
    tourId = TourId.ONBOARDING_PERMISSIONS,
    learnInfo = ScreenLearnInfo("অনুমতি সেটআপ", "কোন Android অনুমতি কেন চাওয়া হচ্ছে এবং সেটি চালু বা বন্ধ থাকলে কী হয় তা আগে থেকেই জানুন।", listOf("যেকোনো কার্ডের (ⓘ) ট্যাপ করে বিস্তারিত পড়ুন।", "Android 13+ সাইডলোড করা APK-তে Accessibility বন্ধ থাকলে আগে App Info → ⋮ → Allow restricted settings চালু করুন।")),
    steps = listOf(
        TourStep("op_acc", "perm_accessibility", "অ্যাক্সেসিবিলিটি সার্ভিস (মূল সুরক্ষা)", "তাৎক্ষণিকভাবে অমনোযোগী অ্যাপ ব্লক করে এবং সেটিংস/আনইনস্টল গার্ড সচল রাখে।"),
        TourStep("op_notif", "perm_notifications", "নোটিফিকেশন", "চলমান টাইমার নোটিফিকেশন, সেশন সমাপ্তি ও সুরক্ষা বিরতির সতর্কবার্তা দেখায়।"),
        TourStep("op_rest", "perm_optional_group", "ঐচ্ছিক সুরক্ষা স্তর", "ওভারলে ব্লক স্ক্রিনকে মসৃণ করে, ইউজেস অ্যাক্সেস ব্যাকআপ দেয় এবং নির্ভুল অ্যালার্ম রুটিন সময়মতো শুরু করে।"),
    ),
)

val OnboardingReadyGuidanceBn = TourDefinition(
    tourId = TourId.ONBOARDING_READY,
    learnInfo = ScreenLearnInfo("প্রস্তুতি যাচাই", "অ্যাপে প্রবেশের আগে অনুমতির অবস্থা, প্রয়োজনীয় অ্যাপ এবং শুরুর সময়সীমা এক নজরে দেখে নিন।", listOf("প্রথম সেশন শুরু করুন চাপলে সাথে সাথেই টাইমার চালু হবে, আর FocusLock ঘুরে দেখুন চাপলে হোম খুলবে।")),
    steps = listOf(TourStep("or_summary", "onboard_ready_summary", "সেটআপ সারসংক্ষেপ", "আপনার অনুমতির প্রস্তুতি, নির্বাচিত অ্যাপের সংখ্যা এবং শুরুর সেশনের সময় দেখাচ্ছে।")),
)
