package com.shawon.focuslock.features.home

import com.shawon.focuslock.core.guidance.ScreenLearnInfo
import com.shawon.focuslock.core.guidance.TourDefinition
import com.shawon.focuslock.core.guidance.TourId
import com.shawon.focuslock.core.guidance.TourStep

val HomeGuidanceBn = TourDefinition(
    tourId = TourId.HOME,
    learnInfo = ScreenLearnInfo(
        title = "হোম স্ক্রিন",
        purpose = "1 মিনিট থেকে 72 ঘণ্টা পর্যন্ত ম্যানুয়াল ফোকাস সেশন শুরু করুন, আগে থেকেই প্রয়োজনীয় অ্যাপ বাছাই করুন এবং আজকের ফোকাস লক্ষ্য দেখুন।",
        keyPoints = listOf(
            "বৃত্তাকার ডায়াল ঘুরিয়ে বা নিচের রুলার স্লাইড করে 5m–120m সেট করুন; ডায়ালের মাঝখানে ট্যাপ করে 72 ঘণ্টা (4320m) পর্যন্ত কাস্টম সময় লিখতে পারবেন।",
            "ফোকাস শুরু করার আগেই প্রয়োজনীয় অ্যাপ বাছাই করুন—সেশন শুরু হলে শেষ না হওয়া পর্যন্ত নতুন অ্যাপ যোগ করা লক থাকে।",
            "উপরের স্ট্যাটাস ব্যাজটি অ্যাক্সেসিবিলিটি, ওভারলে ও ইউজেস অ্যাক্সেসের লাইভ অবস্থা দেখায়।",
        ),
    ),
    steps = listOf(
        TourStep("h_recovery", "home_recovery_card", "বাধাগ্রস্ত সেশন পুনরুদ্ধার", "আগের একটি সেশন মাঝপথে থেমে গিয়েছিল। বাকি সময় চালিয়ে যেতে আবার শুরু ট্যাপ করুন, অথবা অতিক্রান্ত সময় সেভ করে শেষ ট্যাপ করুন।", onlyIfTargetVisible = true),
        TourStep("h_status", "home_protection_pill", "লাইভ সুরক্ষা অবস্থা", "অ্যাপ ব্লকিং অনুমতি সুরক্ষিত, সীমিত নাকি বন্ধ আছে তা এক নজরে দেখায়। ঠিক করতে চাইলে এখানেই ট্যাপ করুন।"),
        TourStep("h_dial", "home_dial", "ফোকাস সময় ডায়াল", "রিং বরাবর আঙুল ঘুরিয়ে 5 থেকে 120 মিনিট ঠিক করুন। মাঝের সময়টিতে ট্যাপ করে 3 দিন (72 ঘণ্টা) পর্যন্ত কাস্টম সময় দিতে পারবেন।"),
        TourStep("h_presets", "home_presets", "কুইক প্রিসেট ও রুলার", "দ্রুত সময়ের জন্য 15m, 30m, 45m, 60m বা কাস্টম ট্যাপ করুন, অথবা নিচের রুলার স্ক্রল করে 5 মিনিট পরপর সেট করুন।"),
        TourStep("h_start", "home_start", "ফোকাস সেশন শুরু", "টাইমার শেষ না হওয়া পর্যন্ত অমনোযোগী অ্যাপ লক রাখবে এবং শুধু প্রয়োজনীয় অ্যাপ, কল, কিবোর্ড ও ঘড়ি খোলা রাখবে।"),
        TourStep("h_progress", "home_today_progress", "আজকের অগ্রগতি ও ধারা", "দৈনিক ফোকাস লক্ষ্যের অগ্রগতি এবং আপনার চলমান দিনের ধারা দেখায়। সম্পন্ন বা সমাপ্ত সেশনই এখানে গণনা হয়।"),
        TourStep("h_essentials", "home_essentials", "প্রয়োজনীয় অ্যাপ", "সেশনের সময় খোলা থাকা অ্যাপগুলো দেখায়। সেশন শুরুর আগেই এখান থেকে অ্যাপ পরিবর্তন করে নিন।"),
    ),
)
