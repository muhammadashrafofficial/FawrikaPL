package com.example.fawrikapl.core.model

/**
 * مصدر واحد لرقم نقاط الجولة، عشان الهوم وشاشة الحساب وشاشة Analyze يعرضوا نفس الرقم.
 *
 * liveGwPoints: صافي محرك اللايف (مجموع نقاط اللاعبين ناقص تكلفة الانتقالات).
 *               بيبقى null قبل ما الجولة تبدأ أو لما مفيش بيانات لايف.
 * settledGwPoints: entry_history.points اللي جاي من /picks/، وده صافي أصلاً
 *                  (الـAPI بيخصم تكلفة الانتقالات قبل ما يرجع الرقم)، فممنوع يتخصم تاني.
 *
 * القاعدة: اللايف لو موجود، وإلا الرقم الرسمي. ومفيش شاشة بتخصم السالب بنفسها.
 */
fun resolveGwPoints(liveGwPoints: Int?, settledGwPoints: Int): Int =
    liveGwPoints ?: settledGwPoints
