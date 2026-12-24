package com.shawon.focuslock.features.apps

import com.shawon.focuslock.core.guidance.ScreenLearnInfo
import com.shawon.focuslock.core.guidance.TourDefinition
import com.shawon.focuslock.core.guidance.TourId
import com.shawon.focuslock.core.guidance.TourStep

val AppPickerGuidanceBn = TourDefinition(
    tourId = TourId.APP_PICKER,
    learnInfo = ScreenLearnInfo(
        title = "প্রয়োজনীয় অ্যাপ বাছাই",
        purpose = "ফোকাস সেশনের সময় কোন ইনস্টল করা অ্যাপগুলো খোলা থাকবে এবং বাকি সব অ্যাপ ব্লক থাকবে তা ঠিক করুন।",
        keyPoints = listOf(
            "ফোন কল, ডায়ালার, কিবোর্ড, অ্যালার্ম, ক্যালকুলেটর ও ফাইল পিকার স্বয়ংক্রিয়ভাবে অনুমোদিত থাকে।",
            "চলমান সেশন বা লক করা রুটিন থাকলে নতুন অ্যাপ যোগ করা লক থাকে; কেবল বাদ দেওয়া যায়।",
        ),
    ),
    steps = listOf(
        TourStep("ap_search", "picker_search", "ইনস্টল করা অ্যাপ খুঁজুন", "স্ক্রল না করে সরাসরি যেকোনো অ্যাপের নাম বা প্যাকেজ লিখে খুঁজে নিন।"),
        TourStep("ap_categories", "picker_categories", "ক্যাটাগরি ফিল্টার ও কুইক অ্যাকশন", "কাজের অ্যাপ, সোশ্যাল বা ভিডিও ফিল্টার করুন, অথবা সব নির্বাচন ও সব বাদ দিন ব্যবহার করুন।", onlyIfTargetVisible = true),
        TourStep("ap_list", "picker_list", "অনুমোদিত অ্যাপ টগল", "টিক দেওয়া অ্যাপ সেশনে খোলা থাকবে; বাকি সব অ্যাপ ব্লক হবে। লক থাকলে কেবল টিক সরানো যাবে।"),
        TourStep("ap_done", "picker_done_bar", "নির্বাচন সেভ করুন", "মোট নির্বাচিত অ্যাপের সংখ্যা দেখায়। পরিবর্তন সেভ করতে সম্পন্ন ট্যাপ করুন।"),
    ),
)
