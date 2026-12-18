package pk.edu.ghsc.erp.data

/** Seed MCQ banks used by the pre-published online exams. */
object QuestionBank {
    private fun q(text: String, a: String, b: String, c: String, d: String, correct: Int, why: String) =
        McqQuestion(text, listOf(a, b, c, d), correct, why)

    fun get(kind: String): List<McqQuestion> = when (kind) {
        "MATH" -> listOf(
            q("What are the roots of x² − 5x + 6 = 0?", "2 and 3", "−2 and −3", "1 and 6", "−1 and 6", 0, "x² − 5x + 6 = (x − 2)(x − 3), so x = 2 or 3."),
            q("Which identity is correct?", "(a + b)² = a² + b²", "(a + b)² = a² + 2ab + b²", "(a − b)² = a² + 2ab + b²", "(a + b)² = a² − 2ab + b²", 1, "Expanding (a + b)(a + b) gives a² + 2ab + b²."),
            q("The discriminant of ax² + bx + c = 0 is:", "b² − 4ac", "b² + 4ac", "4ac − b", "2b − 4ac", 0, "Discriminant D = b² − 4ac decides the nature of the roots."),
            q("If the discriminant is zero, the roots are:", "Complex", "Real and equal", "Real and distinct", "Irrational", 1, "D = 0 gives two equal real roots."),
            q("Factorise: x² − 9", "(x − 3)(x − 3)", "(x + 3)(x + 3)", "(x − 3)(x + 3)", "(x − 9)(x + 1)", 2, "Difference of squares: a² − b² = (a − b)(a + b).")
        )
        "PHYSICS" -> listOf(
            q("The SI unit of force is:", "Joule", "Newton", "Watt", "Pascal", 1, "Force is measured in newtons (N)."),
            q("A body moving with uniform velocity has acceleration:", "Positive", "Negative", "Zero", "Infinite", 2, "Uniform velocity means no change in velocity, so a = 0."),
            q("Which law is also called the law of inertia?", "Newton's first law", "Newton's second law", "Newton's third law", "Law of gravitation", 0, "A body stays at rest or in uniform motion unless acted on by a net force."),
            q("Momentum is the product of:", "Mass and acceleration", "Mass and velocity", "Force and time squared", "Mass and distance", 1, "p = m × v."),
            q("Acceleration due to gravity on Earth is about:", "9.8 m/s²", "98 m/s²", "0.98 m/s²", "1.6 m/s²", 0, "g ≈ 9.8 m/s² near the Earth's surface.")
        )
        "ENGLISH" -> listOf(
            q("Choose the correct sentence.", "He go to school daily.", "He goes to school daily.", "He going to school daily.", "He gone to school daily.", 1, "Third-person singular takes -s/-es in the simple present."),
            q("The passive form of 'She writes a letter' is:", "A letter is written by her.", "A letter was written by her.", "A letter writes her.", "A letter has written by her.", 0, "Simple present passive: is/are + past participle."),
            q("Synonym of 'brave':", "Timid", "Courageous", "Lazy", "Weak", 1, "Courageous means showing courage, like brave."),
            q("Antonym of 'ancient':", "Old", "Historic", "Modern", "Antique", 2, "Modern is the opposite of ancient."),
            q("Fill in the blank: She has lived here ___ 2015.", "for", "since", "from", "during", 1, "Use 'since' with a point in time.")
        )
        "SCIENCE" -> listOf(
            q("Which of these is a living thing?", "Rock", "Water", "Tree", "Table", 2, "Trees grow, respire and reproduce."),
            q("Plants make food by:", "Respiration", "Photosynthesis", "Digestion", "Transpiration", 1, "Photosynthesis uses sunlight, water and CO₂ to make glucose."),
            q("The basic unit of life is the:", "Atom", "Organ", "Cell", "Tissue", 2, "All living things are made of cells."),
            q("Water at 100 °C at sea level:", "Freezes", "Boils", "Condenses", "Sublimes", 1, "The boiling point of water is 100 °C."),
            q("Which gas do humans need to breathe?", "Nitrogen", "Carbon dioxide", "Oxygen", "Hydrogen", 2, "Oxygen is used in cellular respiration.")
        )
        "COMPUTER" -> listOf(
            q("Binary number system uses digits:", "0 and 1", "0 to 7", "0 to 9", "1 and 2", 0, "Base-2 uses only 0 and 1."),
            q("Decimal value of binary 101:", "3", "4", "5", "6", 2, "1×4 + 0×2 + 1×1 = 5."),
            q("Which is an input device?", "Monitor", "Printer", "Keyboard", "Speaker", 2, "A keyboard sends data to the computer."),
            q("CPU stands for:", "Central Processing Unit", "Computer Power Unit", "Central Program Utility", "Control Process Unit", 0, "The CPU is the brain of the computer."),
            q("A step-by-step solution to a problem is called a(n):", "Algorithm", "Browser", "Protocol", "Network", 0, "An algorithm is a finite sequence of instructions.")
        )
        "URDU" -> listOf(
            q("اسم کی تعریف کیا ہے؟", "کسی کام کا ہونا", "کسی شخص، جگہ یا چیز کا نام", "صفت بیان کرنا", "جملہ مکمل کرنا", 1, "اسم کسی شخص، جگہ یا چیز کا نام ہوتا ہے۔"),
            q("'لاہور' کیا ہے؟", "فعل", "صفت", "اسمِ معرفہ", "حرف", 2, "کسی خاص جگہ کا نام اسمِ معرفہ کہلاتا ہے۔"),
            q("'خوبصورت' کس قسم کا لفظ ہے؟", "صفت", "فعل", "ضمیر", "اسم", 0, "صفت اسم کی خوبی بیان کرتی ہے۔"),
            q("'علم' کا متضاد ہے:", "عمل", "جہالت", "عقل", "فہم", 1, "علم کا الٹ جہالت ہے۔"),
            q("علامہ اقبال کو کہا جاتا ہے:", "شاعرِ مشرق", "بابائے قوم", "قائدِ ملت", "مصورِ پاکستان", 0, "علامہ اقبال شاعرِ مشرق کے لقب سے مشہور ہیں۔")
        )
        "ISLAMIAT" -> listOf(
            q("How many pillars of Islam are there?", "Three", "Four", "Five", "Six", 2, "Shahadah, Salah, Zakah, Sawm and Hajj."),
            q("How many surahs are in the Holy Quran?", "99", "110", "114", "120", 2, "The Quran has 114 surahs."),
            q("In which month do Muslims fast?", "Rajab", "Ramadan", "Shaban", "Muharram", 1, "Fasting is obligatory in Ramadan."),
            q("Surah Al-Fatihah is also called:", "Umm-ul-Kitab", "Surah Yasin", "Ayat-ul-Kursi", "Surah Ikhlas", 0, "Al-Fatihah is known as Umm-ul-Kitab (Mother of the Book)."),
            q("Which pillar is performed five times a day?", "Zakah", "Hajj", "Sawm", "Salah", 3, "Salah is offered five times daily.")
        )
        else -> emptyList()
    }
}
