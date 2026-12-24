package com.shawon.focuslock.features.session

import com.shawon.focuslock.core.guidance.ScreenLearnInfo
import com.shawon.focuslock.core.guidance.TourDefinition
import com.shawon.focuslock.core.guidance.TourId
import com.shawon.focuslock.core.guidance.TourStep

val ActiveSessionGuidanceBn = TourDefinition(
    tourId = TourId.ACTIVE_SESSION,
    learnInfo = ScreenLearnInfo(
        title = "সক্রিয় ফোকাস সেশন",
        purpose = "ব্যাকগ্রাউন্ডে অমনোযোগী অ্যাপ ব্লক করে এবং স্ক্রিন বন্ধ বা ফোন রিস্টার্ট হলেও নির্ভুলভাবে বাকি সময় হিসাব রাখে।",
        keyPoints = listOf(
            "প্রয়োজনীয় অ্যাপ খুলতে হোম বাটন চাপুন; অন্য কোনো অ্যাপ খুললে FocusLock আবার ফোকাস স্ক্রিনে ফিরিয়ে আনবে।",
            "ফোন কল, ডায়ালার, কিবোর্ড, অ্যালার্ম, ক্যালকুলেটর ও ফাইল পিকার সবসময় খোলা থাকে।",
            "কঠোর মোড চালু থাকলে টাইমার শেষ হওয়ার আগে জরুরি প্রস্থান লক থাকে।",
        ),
    ),
    steps = listOf(
        TourStep("a_status", "session_status_pill", "সেশন মোড ও স্বাস্থ্য", "কঠোর মোড নাকি সাধারণ সুরক্ষা চলছে তা দেখায়। টাইমার না থামিয়েই লাইভ অনুমতির অবস্থা দেখতে এখানে ট্যাপ করুন।"),
        TourStep("a_torch", "session_torch_pill", "বিল্ট-ইন টর্চ সুইচ", "নোটিফিকেশন শেড না নামিয়েই সেশন স্ক্রিন থেকে সরাসরি ফোনের ফ্ল্যাশলাইট চালু বা বন্ধ করুন।", onlyIfTargetVisible = true),
        TourStep("a_timer", "session_timer_ring", "কাউন্টডাউন ও অ্যাপ ব্লকিং", "বাকি সময় ও শেষ হওয়ার ঘণ্টা দেখায়। প্রয়োজনীয় অ্যাপ ব্যবহার করতে হোম চাপুন—ব্লক করা অ্যাপ খুললেই এখানে ফিরে আসবেন।"),
        TourStep("a_actions", "session_actions", "সময় বৃদ্ধি বা জরুরি প্রস্থান", "দৈনিক সীমা বাকি থাকলে সময় বাড়ান ব্যবহার করুন। কঠোর মোডে প্রস্থান লক থাকে; অন্যথায় 1টি প্যারাসুট টোকেনে সেশন শেষ করা যায়।"),
    ),
)
