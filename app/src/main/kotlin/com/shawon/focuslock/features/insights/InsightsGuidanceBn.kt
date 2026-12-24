package com.shawon.focuslock.features.insights

import com.shawon.focuslock.core.guidance.ScreenLearnInfo
import com.shawon.focuslock.core.guidance.TourDefinition
import com.shawon.focuslock.core.guidance.TourId
import com.shawon.focuslock.core.guidance.TourStep

val InsightsGuidanceBn = TourDefinition(
    tourId = TourId.INSIGHTS,
    learnInfo = ScreenLearnInfo(
        title = "বিশ্লেষণ ও ইতিহাস",
        purpose = "গত 7 বা 14 দিনের দৈনিক ফোকাস ইতিহাস এবং সাম্প্রতিক সেশনগুলো কীভাবে শেষ হয়েছে তা দেখুন।",
        keyPoints = listOf(
            "কেবল সমাপ্ত সেশনগুলো (সম্পন্ন, প্যারাসুট, সমাপ্ত বা বাধাগ্রস্ত) মোট হিসাবে যোগ হয়।",
            "সবুজ বারগুলো বোঝায় সেই দিন আপনি অন্তত একটি সেশন সম্পন্ন করে দৈনিক লক্ষ্য পূরণ করেছেন।",
            "চার্টের যেকোনো বারে ট্যাপ করে ওই তারিখের সঠিক সময় ও অবস্থা দেখুন।",
        ),
    ),
    steps = listOf(
        TourStep("i_range", "insights_range", "7 দিন ও 14 দিনের পরিসর", "গত 1 সপ্তাহ বা 2 সপ্তাহের ধারাবাহিকতা ও মোট ফোকাস সময় তুলনা করুন।"),
        TourStep("i_chart", "insights_chart", "ইন্টারঅ্যাক্টিভ দৈনিক চার্ট", "প্রতিদিনের ফোকাস সময় বারে দেখা যায়—সবুজ মানে লক্ষ্য পূরণ। যেকোনো বারে ট্যাপ করে বিস্তারিত দেখুন।"),
        TourStep("i_metrics", "insights_metrics", "মোট সময় ও গড় সেশন", "এই সপ্তাহ, সর্বমোট ফোকাস, সম্পন্ন সেশন সংখ্যা এবং গড় সেশন দৈর্ঘ্য দেখায়।"),
        TourStep("i_recent", "insights_recent", "সাম্প্রতিক সেশন তালিকা", "সর্বশেষ 15টি সমাপ্ত সেশনের অতিক্রান্ত বনাম পরিকল্পিত সময় ও অবস্থা দেখায়।"),
    ),
)

val ProgressGuidanceBn = TourDefinition(
    tourId = TourId.PROGRESS,
    learnInfo = ScreenLearnInfo(
        title = "অগ্রগতি ও ফোকাস টাওয়ার",
        purpose = "টানা সফল দিনের ধারা, দৈনিক লক্ষ্য পূরণ, বাকি থাকা প্যারাসুট টোকেন এবং ফোকাস টাওয়ার দেখুন।",
        keyPoints = listOf(
            "অন্তত 1টি সম্পন্ন সেশন ও ন্যূনতম মিনিট পূরণ করলে সেই দিনের ধারা গণনা হয় এবং 1 তলা যুক্ত হয়।",
            "সেরা দিন শুধু এক দিনের সর্বোচ্চ ফোকাস সময় দেখায়, যা সর্বোচ্চ ধারার চেয়ে আলাদা।",
            "প্যারাসুট টোকেন সর্বোচ্চ সীমার নিচে থাকলে প্রতিদিন স্বয়ংক্রিয়ভাবে +1 করে রিফিল হয়।",
        ),
    ),
    steps = listOf(
        TourStep("p_streak", "progress_streak", "বর্তমান দিনের ধারা", "আজ বা গতকাল পর্যন্ত টানা লক্ষ্য-পূরণ করা দিনের সংখ্যা দেখায়।"),
        TourStep("p_goal", "progress_daily_goal", "দৈনিক লক্ষ্য ও সেরা দিন", "সেটিংসের দৈনিক লক্ষ্যের বিপরীতে আজকের অগ্রগতি এবং আপনার রেকর্ডের সেরা দিনটি দেখায়।"),
        TourStep("p_meta", "progress_longest_parachute", "সর্বোচ্চ ধারা ও প্যারাসুট", "আপনার সেরা টানা দিনের রেকর্ড এবং আজ বাকি থাকা জরুরি প্রস্থান টোকেনের সংখ্যা দেখায়।"),
        TourStep("p_tower", "progress_tower", "ইন্টারঅ্যাক্টিভ ফোকাস টাওয়ার", "প্রতিটি সফল দিনে টাওয়ারে একটি তলা যুক্ত হয়। যেকোনো তলায় ট্যাপ করে তারিখ ও সময় দেখুন।"),
    ),
)
