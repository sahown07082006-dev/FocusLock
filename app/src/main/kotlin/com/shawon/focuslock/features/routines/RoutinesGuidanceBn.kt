package com.shawon.focuslock.features.routines

import com.shawon.focuslock.core.guidance.ScreenLearnInfo
import com.shawon.focuslock.core.guidance.TourDefinition
import com.shawon.focuslock.core.guidance.TourId
import com.shawon.focuslock.core.guidance.TourStep

val RoutinesGuidanceBn = TourDefinition(
    tourId = TourId.ROUTINES,
    learnInfo = ScreenLearnInfo(
        title = "নির্ধারিত রুটিন",
        purpose = "সপ্তাহের নির্দিষ্ট দিন ও সময়ে ম্যানুয়ালি শুরু করা ছাড়াই স্বয়ংক্রিয় ফোকাস সেশন চালু করুন।",
        keyPoints = listOf(
            "+ ট্যাপ করে নতুন রুটিনের সময়, ব্যাপ্তি, দিন এবং আলাদা প্রয়োজনীয় অ্যাপ সেট করুন।",
            "ডোজ মোডে যেন দেরি না হয়, সেজন্য নির্ভুল অ্যালার্ম অনুমতি দিন।",
            "রুটিন লক চালু থাকলে লক শেষ না হওয়া পর্যন্ত সেটি বন্ধ বা মুছে ফেলা যায় না।",
        ),
    ),
    steps = listOf(
        TourStep("r_alarm", "routines_exact_alarm_banner", "নির্ভুল অ্যালার্ম অনুমতি", "নির্ভুল অ্যালার্ম বন্ধ থাকলে স্ক্রিন অফ অবস্থায় রুটিন দেরিতে শুরু হতে পারে। অনুমতি দিতে এখানে ট্যাপ করুন।", onlyIfTargetVisible = true),
        TourStep("r_add", "routines_add_btn", "নতুন রুটিন তৈরি", "+ ট্যাপ করে রুটিন এডিটরে যান এবং সময়সূচি, repeat দিন ও রুটিন লক সেট করুন।"),
        TourStep("r_list", "routines_list", "রুটিন কার্ড ও নিয়ন্ত্রণ", "প্রতিটি কার্ডে শুরুর সময়, ব্যাপ্তি ও পরবর্তী সময় দেখা যায়। সুইচ দিয়ে চালু/বন্ধ করুন বা কার্ডে ট্যাপ করে সম্পাদনা করুন।"),
    ),
)

val RoutineEditorGuidanceBn = TourDefinition(
    tourId = TourId.ROUTINE_EDITOR,
    learnInfo = ScreenLearnInfo(
        title = "রুটিন এডিটর",
        purpose = "পুনরাবৃত্তি রুটিন কখন চলবে, কোন অ্যাপ খোলা থাকবে এবং রুটিনটি লক করা থাকবে কি না তা সেট করুন।",
        keyPoints = listOf(
            "উপরের পিলটি রুটিনের শুরু ও শেষের পুরো সময়সীমা দেখায়।",
            "দুটি সক্রিয় রুটিনের সময় মিলে গেলে FocusLock নিজে থেকেই সতর্ক করবে।",
            "6h থেকে 15d পর্যন্ত লক করলে রুটিনটি জোরপূর্বক চালু থাকে—কেবল বাড়ানো যায়, বন্ধ করা যায় না।",
        ),
    ),
    steps = listOf(
        TourStep("re_name", "routine_name_field", "রুটিনের নাম", "সহজে চেনার জন্য রুটিনের নাম দিন, যেমন—সকালের পড়া বা ঘুমের লক।"),
        TourStep("re_schedule", "routine_schedule_card", "সময়, ব্যাপ্তি ও পুনরাবৃত্তি", "শুরুর সময়, ব্যাপ্তি (5m–12h) এবং সপ্তাহের দিন বেছে নিন। রুটিন লক থাকলে এগুলো পরিবর্তন করা যায় না।"),
        TourStep("re_apps", "routine_apps_card", "রুটিনের প্রয়োজনীয় অ্যাপ", "ডিফল্ট অ্যাপ রাখতে পারেন অথবা শুধু এই রুটিনের জন্য আলাদা অ্যাপ তালিকা সেভ করতে পারেন।"),
        TourStep("re_lock", "routine_lock_card", "রুটিন কমিটমেন্ট লক", "6h–15d ট্যাপ করে রুটিন লক করুন। লক অবস্থায় এটি বন্ধ, পরিবর্তন বা ডিলিট করা যাবে না।"),
    ),
)
