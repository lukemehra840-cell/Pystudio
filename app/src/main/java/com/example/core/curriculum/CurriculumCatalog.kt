package com.example.core.curriculum

import androidx.compose.ui.graphics.Color

enum class CurriculumTrack(
    val id: String,
    val displayName: String,
    val extension: String,
    val badgeColor: Color,
    val description: String
) {
    PYTHON(
        id = "python",
        displayName = "Python",
        extension = "py",
        badgeColor = Color(0xFF0A84FF),
        description = "Core Python 3.12 executed offline"
    ),
    CLASS_XI_CS(
        id = "class11",
        displayName = "Class XI CS",
        extension = "py",
        badgeColor = Color(0xFF30D158),
        description = "NCERT / CBSE Class XI Computer Science"
    ),
    CLASS_XII_CS(
        id = "class12",
        displayName = "Class XII CS",
        extension = "py",
        badgeColor = Color(0xFFFF9F0A),
        description = "Functions, Files, Stacks & SQL for Class XII"
    ),
    SQL(
        id = "sql",
        displayName = "SQL Lab",
        extension = "sql",
        badgeColor = Color(0xFF5AC8FA),
        description = "Real on-device SQLite queries + MySQL notes"
    ),
    HTML5(
        id = "html5",
        displayName = "HTML5",
        extension = "html",
        badgeColor = Color(0xFFFF6B35),
        description = "Semantic markup, forms & accessibility"
    ),
    CSS3(
        id = "css3",
        displayName = "CSS3",
        extension = "css",
        badgeColor = Color(0xFFBF5AF2),
        description = "Flexbox, Grid & responsive styling"
    ),
    JAVASCRIPT(
        id = "javascript",
        displayName = "JavaScript",
        extension = "js",
        badgeColor = Color(0xFFFFD60A),
        description = "ES6+, DOM events & async patterns"
    ),
    CS_FUNDAMENTALS(
        id = "cs_fundamentals",
        displayName = "CS Core",
        extension = "py",
        badgeColor = Color(0xFF64D2FF),
        description = "Binary, Boolean logic & networking"
    ),
    GIT_APIS(
        id = "git_apis",
        displayName = "Git & APIs",
        extension = "py",
        badgeColor = Color(0xFFFF375F),
        description = "Version control workflows & JSON APIs"
    ),
    DSA(
        id = "dsa",
        displayName = "DSA",
        extension = "py",
        badgeColor = Color(0xFF34D399),
        description = "Algorithms, searching, sorting & stacks"
    )
}

enum class VerificationKind {
    PYTHON_EXECUTION,
    SQL_EXECUTION,
    WEB_STRUCTURE
}

data class CodeWalkthroughLine(
    val code: String,
    val explainEn: String,
    val explainHi: String,
    val explainHinglish: String
) {
    fun explanationFor(lang: String): String = when (lang) {
        "Hindi" -> explainHi
        "Hinglish" -> explainHinglish
        else -> explainEn
    }
}

data class AssessmentTestCase(
    val label: String,
    val stdinLines: List<String> = emptyList(),
    val appendedPythonCheck: String = "",
    val expectedOutputContains: List<String> = emptyList(),
    val expectedExactTrimmed: String? = null,
    val sqlSeedStatements: List<String> = emptyList(),
    val requiredWebPatterns: List<String> = emptyList()
)

data class LessonMcq(
    val questionEn: String,
    val questionHi: String,
    val questionHinglish: String,
    val options: List<String>,
    val correctIndex: Int,
    val explanationEn: String
) {
    fun questionFor(lang: String): String = when (lang) {
        "Hindi" -> questionHi
        "Hinglish" -> questionHinglish
        else -> questionEn
    }
}

data class VivaQa(
    val question: String,
    val answer: String
)

data class CurriculumLesson(
    val id: String,
    val track: CurriculumTrack,
    val unitTitle: String,
    val number: Int,
    val title: String,
    val difficulty: String,
    val xpReward: Int,
    val fileName: String,
    val verificationKind: VerificationKind,
    val summaryEn: String,
    val summaryHi: String,
    val summaryHinglish: String,
    val hint: String,
    val starterCode: String,
    val solutionCode: String,
    val walkthrough: List<CodeWalkthroughLine>,
    val testCases: List<AssessmentTestCase>,
    val mcq: LessonMcq,
    val vivaQuestions: List<VivaQa>
) {
    fun summaryFor(lang: String): String = when (lang) {
        "Hindi" -> summaryHi
        "Hinglish" -> summaryHinglish
        else -> summaryEn
    }
}

object CurriculumCatalog {

    private val coreLessons: List<CurriculumLesson> = listOf(
        // ==================== PYTHON TRACK ====================
        CurriculumLesson(
            id = "basics_print",
            track = CurriculumTrack.PYTHON,
            unitTitle = "Unit 1 · Python Foundations",
            number = 1,
            title = "Variables, Types & f-Strings",
            difficulty = "Beginner",
            xpReward = 25,
            fileName = "lesson_py_1.py",
            verificationKind = VerificationKind.PYTHON_EXECUTION,
            summaryEn = "Variables bind names to values in memory. Use f-strings to format variables directly inside text without manual concatenation.",
            summaryHi = "वेरिएबल मेमोरी में मान को एक नाम देते हैं। f-strings की मदद से आप टेक्स्ट के भीतर सीधे वेरिएबल को फ़ॉर्मेट कर सकते हैं।",
            summaryHinglish = "Variables values ko name dete hain. f-strings use karke bina + lagaye clean formatted output print karo.",
            hint = "Make sure your script prints Hello from Python 3.12!",
            starterCode = "language = \"Python\"\nversion = 3.12\nprint(f\"Hello from {language} {version}!\")",
            solutionCode = "language = \"Python\"\nversion = 3.12\nprint(f\"Hello from {language} {version}!\")",
            walkthrough = listOf(
                CodeWalkthroughLine(
                    "language = \"Python\"",
                    "Creates a string (str) variable named language.",
                    "language नाम का स्ट्रिंग (str) वेरिएबल बनाता है।",
                    "language naam ka string variable banata hai."
                ),
                CodeWalkthroughLine(
                    "version = 3.12",
                    "Stores a floating-point number (float).",
                    "दशमलव संख्या (float) को वेरिएबल में सेव करता है।",
                    "Decimal number (float) ko store karta hai."
                ),
                CodeWalkthroughLine(
                    "print(f\"Hello from {language} {version}!\")",
                    "Evaluates expressions inside {} and prints the formatted line.",
                    "{} के भीतर के वेरिएबल का मान रखकर लाइन प्रिंट करता है।",
                    "{} ke andar ke variables replace karke output print karta hai."
                )
            ),
            testCases = listOf(
                AssessmentTestCase(
                    label = "Outputs formatted greeting",
                    expectedExactTrimmed = "Hello from Python 3.12!"
                )
            ),
            mcq = LessonMcq(
                questionEn = "What is the data type of version = 3.12 in Python?",
                questionHi = "Python में version = 3.12 का डेटा टाइप क्या है?",
                questionHinglish = "Python mein version = 3.12 ka data type kya hota hai?",
                options = listOf("int", "float", "str", "bool"),
                correctIndex = 1,
                explanationEn = "Numbers containing a decimal point are stored as float in Python."
            ),
            vivaQuestions = listOf(
                VivaQa("Why is Python called dynamically typed?", "Variable types are inferred at runtime from the assigned object rather than declared upfront."),
                VivaQa("What does the f prefix before a string mean?", "It marks a formatted string literal (f-string) that evaluates expressions inside curly braces.")
            )
        ),
        CurriculumLesson(
            id = "math_operators",
            track = CurriculumTrack.PYTHON,
            unitTitle = "Unit 1 · Python Foundations",
            number = 2,
            title = "Operators & math Module",
            difficulty = "Beginner",
            xpReward = 25,
            fileName = "lesson_py_2.py",
            verificationKind = VerificationKind.PYTHON_EXECUTION,
            summaryEn = "Python provides floor division (//), exponentiation (**), modulo (%), and the built-in math library for square roots and trigonometry.",
            summaryHi = "Python में फ़्लोर डिवीजन (//), घात (**), मॉड्यूलो (%) और वर्गमूल के लिए math मॉड्यूल उपलब्ध है।",
            summaryHinglish = "Arithmetic operators (**, //, %) aur built-in math module use karke fast offline calculations karo.",
            hint = "Call math.sqrt(144) and print 2 ** 8.",
            starterCode = "import math\nprint(\"sqrt(144) =\", math.sqrt(144))\nprint(\"2 ** 8 =\", 2 ** 8)",
            solutionCode = "import math\nprint(\"sqrt(144) =\", math.sqrt(144))\nprint(\"2 ** 8 =\", 2 ** 8)",
            walkthrough = listOf(
                CodeWalkthroughLine(
                    "import math",
                    "Loads Python's standard math module.",
                    "Python का मानक math मॉड्यूल लोड करता है।",
                    "Standard math module import karta hai."
                ),
                CodeWalkthroughLine(
                    "print(\"sqrt(144) =\", math.sqrt(144))",
                    "math.sqrt() always returns a float (12.0).",
                    "math.sqrt() हमेशा float मान (12.0) देता है।",
                    "math.sqrt(144) float value 12.0 return karta hai."
                ),
                CodeWalkthroughLine(
                    "print(\"2 ** 8 =\", 2 ** 8)",
                    "** raises 2 to the power of 8, yielding 256.",
                    "** ऑपरेटर 2 की घात 8 (256) निकालता है।",
                    "** power operator hai, 2^8 = 256 deta hai."
                )
            ),
            testCases = listOf(
                AssessmentTestCase(
                    label = "Computes square root and exponent",
                    expectedOutputContains = listOf("12.0", "256")
                )
            ),
            mcq = LessonMcq(
                questionEn = "What does 17 // 5 evaluate to in Python?",
                questionHi = "Python में 17 // 5 का परिणाम क्या होगा?",
                questionHinglish = "Python mein 17 // 5 ka result kya aayega?",
                options = listOf("3.4", "3", "2", "4"),
                correctIndex = 1,
                explanationEn = "The // operator performs floor division, discarding the fractional remainder."
            ),
            vivaQuestions = listOf(
                VivaQa("Difference between / and // in Python 3?", "/ always returns a float division result; // returns the floor quotient.")
            )
        ),
        CurriculumLesson(
            id = "loops_range",
            track = CurriculumTrack.PYTHON,
            unitTitle = "Unit 2 · Control Flow",
            number = 3,
            title = "Conditions & for Loops",
            difficulty = "Beginner",
            xpReward = 30,
            fileName = "lesson_py_3.py",
            verificationKind = VerificationKind.PYTHON_EXECUTION,
            summaryEn = "Combine range() loops with if conditions to filter values and accumulate results into lists.",
            summaryHi = "range() लूप और if कंडीशन को मिलाकर डेटा फ़िल्टर करें और लिस्ट में सेव करें।",
            summaryHinglish = "for loop aur if condition combine karke even numbers filter karo.",
            hint = "Iterate i from 0 to 9 and collect values where i % 2 == 0.",
            starterCode = "evens = []\nfor i in range(10):\n    if i % 2 == 0:\n        evens.append(i)\nprint(\"Evens:\", evens)",
            solutionCode = "evens = []\nfor i in range(10):\n    if i % 2 == 0:\n        evens.append(i)\nprint(\"Evens:\", evens)",
            walkthrough = listOf(
                CodeWalkthroughLine("evens = []", "Initializes an empty list.", "एक खाली लिस्ट बनाता है।", "Empty list initialize karta hai."),
                CodeWalkthroughLine("for i in range(10):", "Loops i through 0, 1, 2, ..., 9.", "i को 0 से 9 तक चलाता है।", "0 se 9 tak loop chalata hai."),
                CodeWalkthroughLine("if i % 2 == 0:", "True only when i is divisible by 2.", "जांचता है कि i 2 से विभाज्य है या नहीं।", "Check karta hai ki number even hai ya nahi.")
            ),
            testCases = listOf(
                AssessmentTestCase(
                    label = "Filters even numbers 0..8",
                    expectedOutputContains = listOf("[0, 2, 4, 6, 8]")
                )
            ),
            mcq = LessonMcq(
                questionEn = "Which numbers are generated by range(2, 8, 2)?",
                questionHi = "range(2, 8, 2) से कौन सी संख्याएँ बनती हैं?",
                questionHinglish = "range(2, 8, 2) se kaun se numbers milte hain?",
                options = listOf("2, 4, 6, 8", "2, 4, 6", "0, 2, 4, 6", "2, 3, 4, 5, 6, 7"),
                correctIndex = 1,
                explanationEn = "range(start, stop, step) excludes the stop value (8)."
            ),
            vivaQuestions = listOf(
                VivaQa("Does range(1, 5) include 5?", "No, the stop argument in range() is exclusive, so it generates 1, 2, 3, 4.")
            )
        ),
        CurriculumLesson(
            id = "lists_dicts",
            track = CurriculumTrack.PYTHON,
            unitTitle = "Unit 2 · Data Structures",
            number = 4,
            title = "Comprehensions & Dictionaries",
            difficulty = "Intermediate",
            xpReward = 35,
            fileName = "lesson_py_4.py",
            verificationKind = VerificationKind.PYTHON_EXECUTION,
            summaryEn = "List comprehensions transform sequences concisely, while dictionaries map unique keys to structured values in O(1) average lookup time.",
            summaryHi = "लिस्ट कॉम्प्रिहेंशन कम कोड में नई लिस्ट बनाता है, और डिक्शनरी कुंजी-मान (key-value) जोड़े तेज़ी से खोजती है।",
            summaryHinglish = "List comprehension se ek line mein squares banao aur dictionary mein key-value pairs store karo.",
            hint = "Build squares for 1..5 ([1, 4, 9, 16, 25]) and print them.",
            starterCode = "squares = [x * x for x in range(1, 6)]\nprofile = {\"ide\": \"PyStudio\", \"squares\": squares}\nprint(profile[\"ide\"], squares)",
            solutionCode = "squares = [x * x for x in range(1, 6)]\nprofile = {\"ide\": \"PyStudio\", \"squares\": squares}\nprint(profile[\"ide\"], squares)",
            walkthrough = listOf(
                CodeWalkthroughLine("squares = [x * x for x in range(1, 6)]", "Computes squares for 1 through 5 in one expression.", "1 से 5 तक के वर्ग एक लाइन में निकालता है।", "1 se 5 tak ke squares list mein banata hai."),
                CodeWalkthroughLine("profile = {\"ide\": \"PyStudio\", \"squares\": squares}", "Creates a dict mapping string keys to values.", "कुंजी और मान के साथ डिक्शनरी बनाता है।", "Key-value dictionary banata hai.")
            ),
            testCases = listOf(
                AssessmentTestCase(
                    label = "Builds squares 1..25",
                    expectedOutputContains = listOf("PyStudio", "[1, 4, 9, 16, 25]")
                )
            ),
            mcq = LessonMcq(
                questionEn = "Which key lookup safely returns None instead of raising KeyError?",
                questionHi = "कौन सा मेथड कुंजी न मिलने पर KeyError की बजाय None लौटाता है?",
                questionHinglish = "Key missing hone par KeyError se bachne ke liye kaunsa method use karte hain?",
                options = listOf("d[key]", "d.get(key)", "d.fetch(key)", "d.find(key)"),
                correctIndex = 1,
                explanationEn = "dict.get(key, default) returns None (or default) if the key is absent."
            ),
            vivaQuestions = listOf(
                VivaQa("Can a list be used as a dictionary key?", "No, dictionary keys must be hashable (immutable), like str, int, or tuple of immutables.")
            )
        ),
        CurriculumLesson(
            id = "functions_recursion",
            track = CurriculumTrack.PYTHON,
            unitTitle = "Unit 3 · Functions & OOP",
            number = 5,
            title = "Functions & Recursion",
            difficulty = "Intermediate",
            xpReward = 35,
            fileName = "lesson_py_5.py",
            verificationKind = VerificationKind.PYTHON_EXECUTION,
            summaryEn = "Define reusable functions with def. A recursive function calls itself with a smaller subproblem until reaching a base case.",
            summaryHi = "def के साथ फ़ंक्शन बनाएँ। रिकर्सिव फ़ंक्शन बेस केस पहुँचने तक स्वयं को कॉल करता है।",
            summaryHinglish = "factorial(n) function likho jo base case n <= 1 par 1 return kare aur baaki ke liye n * factorial(n-1).",
            hint = "Define def factorial(n): so factorial(5) == 120 and factorial(0) == 1.",
            starterCode = "def factorial(n):\n    return 1 if n <= 1 else n * factorial(n - 1)\n\nprint(\"5! =\", factorial(5))",
            solutionCode = "def factorial(n):\n    return 1 if n <= 1 else n * factorial(n - 1)\n\nprint(\"5! =\", factorial(5))",
            walkthrough = listOf(
                CodeWalkthroughLine("def factorial(n):", "Declares a function taking integer n.", "n पैरामीटर लेने वाला फ़ंक्शन परिभाषित करता है।", "Function declare karta hai parameter n ke saath."),
                CodeWalkthroughLine("return 1 if n <= 1 else n * factorial(n - 1)", "Stops at n <= 1 (base case) and multiplies downward otherwise.", "n <= 1 पर रुकता है, अन्यथा रिकर्सिव गुणा करता है।", "Base case par 1 return karta hai warna recursion chalata hai.")
            ),
            testCases = listOf(
                AssessmentTestCase(
                    label = "Prints 5! = 120",
                    expectedOutputContains = listOf("120")
                ),
                AssessmentTestCase(
                    label = "Verifies factorial(0) and factorial(6)",
                    appendedPythonCheck = "\nassert factorial(0) == 1, 'factorial(0) must be 1'\nassert factorial(6) == 720, 'factorial(6) must be 720'\nprint('TEST_OK')",
                    expectedOutputContains = listOf("TEST_OK")
                )
            ),
            mcq = LessonMcq(
                questionEn = "What happens if a recursive function lacks a base case?",
                questionHi = "यदि किसी रिकर्सिव फ़ंक्शन में बेस केस न हो तो क्या होगा?",
                questionHinglish = "Agar recursive function mein base case na ho toh kya hota hai?",
                options = listOf("Returns 0", "SyntaxError", "RecursionError (stack overflow)", "Returns None"),
                correctIndex = 2,
                explanationEn = "Without a terminating base case, Python exceeds its maximum recursion depth."
            ),
            vivaQuestions = listOf(
                VivaQa("What are the two mandatory parts of recursion?", "A terminating base case and a recursive step that moves toward the base case.")
            )
        ),
        CurriculumLesson(
            id = "oop_classes",
            track = CurriculumTrack.PYTHON,
            unitTitle = "Unit 3 · Functions & OOP",
            number = 6,
            title = "Object-Oriented Python",
            difficulty = "Intermediate",
            xpReward = 40,
            fileName = "lesson_py_6.py",
            verificationKind = VerificationKind.PYTHON_EXECUTION,
            summaryEn = "Classes bundle state (__init__ attributes) and behavior (methods) into reusable blueprints.",
            summaryHi = "क्लास डेटा (__init__ एट्रिब्यूट्स) और व्यवहार (मेथड्स) को एक साथ संगठित करती है।",
            summaryHinglish = "Class blueprint hoti hai jisme __init__ attributes set karta hai aur methods behavior define karte hain.",
            hint = "Ensure Vector(3, 4).length() returns 5.0.",
            starterCode = "class Vector:\n    def __init__(self, x, y):\n        self.x = x\n        self.y = y\n    def length(self):\n        return (self.x ** 2 + self.y ** 2) ** 0.5\n\nv = Vector(3, 4)\nprint(\"Length:\", v.length())",
            solutionCode = "class Vector:\n    def __init__(self, x, y):\n        self.x = x\n        self.y = y\n    def length(self):\n        return (self.x ** 2 + self.y ** 2) ** 0.5\n\nv = Vector(3, 4)\nprint(\"Length:\", v.length())",
            walkthrough = listOf(
                CodeWalkthroughLine("def __init__(self, x, y):", "Constructor called automatically when creating Vector(x, y).", "नया ऑब्जेक्ट बनाते समय स्वतः चलने वाला कंस्ट्रक्टर।", "Object banate waqt auto call hone wala constructor."),
                CodeWalkthroughLine("return (self.x ** 2 + self.y ** 2) ** 0.5", "Computes Euclidean length using Pythagoras theorem.", "पाइथागोरस प्रमेय से वेक्टर की लंबाई निकालता है।", "Pythagoras formula se vector length calculate karta hai.")
            ),
            testCases = listOf(
                AssessmentTestCase(
                    label = "Vector(3, 4).length() == 5.0",
                    expectedOutputContains = listOf("5.0")
                ),
                AssessmentTestCase(
                    label = "Vector(5, 12).length() == 13.0",
                    appendedPythonCheck = "\nassert Vector(5, 12).length() == 13.0\nprint('VEC_OK')",
                    expectedOutputContains = listOf("VEC_OK")
                )
            ),
            mcq = LessonMcq(
                questionEn = "What does the first parameter 'self' refer to in a class method?",
                questionHi = "क्लास मेथड में पहला पैरामीटर 'self' किसे दर्शाता है?",
                questionHinglish = "Class method mein 'self' kisko refer karta hai?",
                options = listOf("The parent module", "The current object instance", "A global variable", "The return value"),
                correctIndex = 1,
                explanationEn = "self binds the method call to the specific instance whose attributes are being accessed."
            ),
            vivaQuestions = listOf(
                VivaQa("What is encapsulation?", "Grouping data and the methods that operate on that data inside a single class unit.")
            )
        ),

        // ==================== CLASS XI CS TRACK ====================
        CurriculumLesson(
            id = "c11_number_systems",
            track = CurriculumTrack.CLASS_XI_CS,
            unitTitle = "Class XI · Unit 1: Computer Systems",
            number = 1,
            title = "Binary, Octal & Hex Conversions",
            difficulty = "Class XI",
            xpReward = 30,
            fileName = "c11_number_systems.py",
            verificationKind = VerificationKind.PYTHON_EXECUTION,
            summaryEn = "Computers encode all data in binary (base 2). Python's built-in bin(), oct(), and hex() convert decimal integers directly.",
            summaryHi = "कंप्यूटर सारा डेटा बाइनरी (आधार 2) में सेव करता है। Python में bin(), oct() और hex() से दशमलव संख्या बदली जाती है।",
            summaryHinglish = "Class XI Exam topic: decimal number ko bin(), oct(), hex() aur int('1010', 2) se convert karna seekho.",
            hint = "Convert decimal 42 using bin(42), oct(42), and hex(42).",
            starterCode = "num = 42\nprint(\"Binary:\", bin(num))\nprint(\"Octal:\", oct(num))\nprint(\"Hex:\", hex(num))",
            solutionCode = "num = 42\nprint(\"Binary:\", bin(num))\nprint(\"Octal:\", oct(num))\nprint(\"Hex:\", hex(num))",
            walkthrough = listOf(
                CodeWalkthroughLine("bin(num)", "Returns '0b101010' (base 2 representation).", "'0b101010' बाइनरी स्ट्रिंग लौटाता है।", "Base 2 binary string '0b101010' return karta hai."),
                CodeWalkthroughLine("hex(num)", "Returns '0x2a' (base 16 representation).", "'0x2a' हेक्साडेसिमल स्ट्रिंग लौटाता है।", "Base 16 hex string '0x2a' return karta hai.")
            ),
            testCases = listOf(
                AssessmentTestCase(
                    label = "Converts 42 to binary, octal, hex",
                    expectedOutputContains = listOf("0b101010", "0o52", "0x2a")
                )
            ),
            mcq = LessonMcq(
                questionEn = "What is the decimal value of binary 1101?",
                questionHi = "बाइनरी 1101 का दशमलव मान क्या है?",
                questionHinglish = "Binary 1101 ki decimal value kya hoti hai?",
                options = listOf("11", "12", "13", "15"),
                correctIndex = 2,
                explanationEn = "1*8 + 1*4 + 0*2 + 1*1 = 13."
            ),
            vivaQuestions = listOf(
                VivaQa("How many bits make 1 byte and 1 nibble?", "1 byte = 8 bits; 1 nibble = 4 bits."),
                VivaQa("Why is Unicode (UTF-8) preferred over ASCII?", "ASCII supports only 128 characters, whereas Unicode covers global scripts including Devanagari/Hindi.")
            )
        ),
        CurriculumLesson(
            id = "c11_string_slicing",
            track = CurriculumTrack.CLASS_XI_CS,
            unitTitle = "Class XI · Unit 2: Python Programming",
            number = 2,
            title = "String Slicing & Palindrome Check",
            difficulty = "Class XI",
            xpReward = 35,
            fileName = "c11_palindrome.py",
            verificationKind = VerificationKind.PYTHON_EXECUTION,
            summaryEn = "Strings are immutable sequences. Slicing with [::-1] reverses a string cleanly for palindrome verification — a classic Class XI board practical.",
            summaryHi = "स्ट्रिंग अपरिवर्तनीय (immutable) होती हैं। [::-1] स्लाइसिंग से स्ट्रिंग उलट कर पैलिंड्रोम जांचा जाता है।",
            summaryHinglish = "Class XI practical favorite: word[::-1] se string reverse karke palindrome function check karo.",
            hint = "Define is_palindrome(text) ignoring case and print results for 'Radar' and 'Python'.",
            starterCode = "def is_palindrome(text):\n    cleaned = text.lower()\n    return cleaned == cleaned[::-1]\n\nprint(\"Radar ->\", is_palindrome(\"Radar\"))\nprint(\"Python ->\", is_palindrome(\"Python\"))",
            solutionCode = "def is_palindrome(text):\n    cleaned = text.lower()\n    return cleaned == cleaned[::-1]\n\nprint(\"Radar ->\", is_palindrome(\"Radar\"))\nprint(\"Python ->\", is_palindrome(\"Python\"))",
            walkthrough = listOf(
                CodeWalkthroughLine("cleaned = text.lower()", "Normalizes case so 'Radar' matches 'radar'.", "सभी अक्षरों को छोटे (lowercase) में बदलता है।", "Case-insensitive check ke liye lowercase mein convert karta hai."),
                CodeWalkthroughLine("cleaned[::-1]", "Slices from end to start with step -1.", "स्ट्रिंग को अंत से शुरू तक उलट देता है।", "Step -1 se string ko reverse kar deta hai.")
            ),
            testCases = listOf(
                AssessmentTestCase(
                    label = "Checks Radar=True and Python=False",
                    expectedOutputContains = listOf("True", "False")
                ),
                AssessmentTestCase(
                    label = "Tests additional words",
                    appendedPythonCheck = "\nassert is_palindrome('Level') is True\nassert is_palindrome('Code') is False\nprint('PAL_OK')",
                    expectedOutputContains = listOf("PAL_OK")
                )
            ),
            mcq = LessonMcq(
                questionEn = "What does 'PyStudio'[2:6] return?",
                questionHi = "'PyStudio'[2:6] का आउटपुट क्या होगा?",
                questionHinglish = "'PyStudio'[2:6] slice karne par kya milega?",
                options = listOf("Stud", "Studi", "yStu", "tudi"),
                correctIndex = 0,
                explanationEn = "Indices 2, 3, 4, 5 are 'S', 't', 'u', 'd'."
            ),
            vivaQuestions = listOf(
                VivaQa("Are Python strings mutable or immutable?", "Immutable — individual characters cannot be modified in place.")
            )
        ),
        CurriculumLesson(
            id = "c11_tuples_dicts",
            track = CurriculumTrack.CLASS_XI_CS,
            unitTitle = "Class XI · Unit 2: Collections",
            number = 3,
            title = "Student Marks Dictionary & Topper",
            difficulty = "Class XI",
            xpReward = 40,
            fileName = "c11_marks_dict.py",
            verificationKind = VerificationKind.PYTHON_EXECUTION,
            summaryEn = "Store student roll records in a dictionary and compute class average and highest scorer using items() and max().",
            summaryHi = "डिक्शनरी में छात्रों के अंक सेव करें और औसत तथा टॉपर निकालें।",
            summaryHinglish = "Dictionary mein students ke marks store karke average aur topper name print karo.",
            hint = "Calculate average = sum(marks.values()) / len(marks) and find the highest scorer.",
            starterCode = "marks = {\"Aarav\": 88, \"Diya\": 96, \"Kabir\": 80}\navg = sum(marks.values()) / len(marks)\ntopper = max(marks, key=marks.get)\nprint(f\"Average: {avg:.1f}\")\nprint(f\"Topper: {topper} ({marks[topper]})\")",
            solutionCode = "marks = {\"Aarav\": 88, \"Diya\": 96, \"Kabir\": 80}\navg = sum(marks.values()) / len(marks)\ntopper = max(marks, key=marks.get)\nprint(f\"Average: {avg:.1f}\")\nprint(f\"Topper: {topper} ({marks[topper]})\")",
            walkthrough = listOf(
                CodeWalkthroughLine("sum(marks.values()) / len(marks)", "Adds all marks and divides by student count.", "सभी अंकों का योग करके छात्रों की संख्या से भाग देता है।", "Total marks ko total students se divide karke average nikalta hai."),
                CodeWalkthroughLine("max(marks, key=marks.get)", "Finds the key whose dictionary value is largest.", "सबसे अधिक अंक वाले छात्र का नाम खोजता है।", "Highest value wali key (student name) return karta hai.")
            ),
            testCases = listOf(
                AssessmentTestCase(
                    label = "Computes Average 88.0 and Topper Diya",
                    expectedOutputContains = listOf("88.0", "Diya", "96")
                )
            ),
            mcq = LessonMcq(
                questionEn = "Which collection guarantees immutability and uses parentheses ()?",
                questionHi = "कौन सा डेटा स्ट्रक्चर अपरिवर्तनीय होता है और () कोष्ठक उपयोग करता है?",
                questionHinglish = "Kaunsa collection immutable hota hai aur () brackets use karta hai?",
                options = listOf("List", "Tuple", "Dictionary", "Set"),
                correctIndex = 1,
                explanationEn = "Tuples are ordered, immutable sequences defined with parentheses."
            ),
            vivaQuestions = listOf(
                VivaQa("How do you create a single-element tuple?", "Include a trailing comma, e.g., t = (5,). Without the comma it is just an int.")
            )
        ),

        // ==================== CLASS XII CS TRACK ====================
        CurriculumLesson(
            id = "c12_file_handling",
            track = CurriculumTrack.CLASS_XII_CS,
            unitTitle = "Class XII · Unit 1: File Handling",
            number = 1,
            title = "Text File Read, Write & Word Count",
            difficulty = "Class XII",
            xpReward = 40,
            fileName = "c12_file_io.py",
            verificationKind = VerificationKind.PYTHON_EXECUTION,
            summaryEn = "Use the with open(...) context manager to safely write and read text files without leaking file handles.",
            summaryHi = "with open(...) का उपयोग करके टेक्स्ट फ़ाइल को सुरक्षित रूप से लिखें और पढ़ें।",
            summaryHinglish = "Class XII Board mandatory topic: with open() se file write karke lines aur words count karo.",
            hint = "Write lines to notes.txt, then read it back and print the word count.",
            starterCode = "with open(\"notes.txt\", \"w\") as f:\n    f.write(\"Python file handling is clean\\nPractice daily\")\n\nwith open(\"notes.txt\", \"r\") as f:\n    content = f.read()\n\nwords = content.split()\nprint(\"Words:\", len(words))",
            solutionCode = "with open(\"notes.txt\", \"w\") as f:\n    f.write(\"Python file handling is clean\\nPractice daily\")\n\nwith open(\"notes.txt\", \"r\") as f:\n    content = f.read()\n\nwords = content.split()\nprint(\"Words:\", len(words))",
            walkthrough = listOf(
                CodeWalkthroughLine("with open(\"notes.txt\", \"w\") as f:", "Opens notes.txt for writing and closes it automatically.", "फ़ाइल को लिखने के लिए खोलता है और स्वतः बंद करता है।", "Write mode mein file kholta hai aur block khatam hote hi auto-close karta hai."),
                CodeWalkthroughLine("words = content.split()", "Splits text on whitespace into a list of words.", "टेक्स्ट को शब्दों की लिस्ट में विभाजित करता है।", "Spaces/newlines par split karke words list banata hai.")
            ),
            testCases = listOf(
                AssessmentTestCase(
                    label = "Writes, reads, and counts 7 words",
                    expectedOutputContains = listOf("Words: 7")
                )
            ),
            mcq = LessonMcq(
                questionEn = "Which file mode appends data at the end without erasing existing content?",
                questionHi = "कौन सा फ़ाइल मोड पुराने डेटा को मिटाए बिना अंत में नया डेटा जोड़ता है?",
                questionHinglish = "Purana data delete kiye bina file ke end mein likhne ka mode kaunsa hai?",
                options = listOf("'r'", "'w'", "'a'", "'x'"),
                correctIndex = 2,
                explanationEn = "'a' (append) preserves existing content and writes at the end of the file."
            ),
            vivaQuestions = listOf(
                VivaQa("Difference between read(), readline(), and readlines()?", "read() returns entire content as one str; readline() returns one line; readlines() returns a list of all lines."),
                VivaQa("Why is 'with open()' preferred over open() + close()?", "It guarantees the file is closed automatically even if an exception occurs.")
            )
        ),
        CurriculumLesson(
            id = "c12_stack_lifo",
            track = CurriculumTrack.CLASS_XII_CS,
            unitTitle = "Class XII · Unit 1: Data Structures",
            number = 2,
            title = "Stack Implementation (LIFO Push & Pop)",
            difficulty = "Class XII",
            xpReward = 45,
            fileName = "c12_stack.py",
            verificationKind = VerificationKind.PYTHON_EXECUTION,
            summaryEn = "A Stack follows Last-In First-Out (LIFO). Implement push(), pop(), and underflow checking using a Python list — a high-weightage Class XII exam question.",
            summaryHi = "स्टैक Last-In First-Out (LIFO) सिद्धांत पर काम करता है। Python लिस्ट से push() और pop() बनाएँ।",
            summaryHinglish = "CBSE 3-mark guaranteed question: Python list se Stack ke push(), pop() aur empty underflow check implement karo.",
            hint = "Implement push(stack, item) and pop_item(stack) returning 'Underflow' when empty.",
            starterCode = "def push(stack, item):\n    stack.append(item)\n\ndef pop_item(stack):\n    if not stack:\n        return \"Underflow\"\n    return stack.pop()\n\ns = []\npush(s, 10)\npush(s, 20)\npush(s, 30)\nprint(\"Popped:\", pop_item(s))\nprint(\"Remaining:\", s)",
            solutionCode = "def push(stack, item):\n    stack.append(item)\n\ndef pop_item(stack):\n    if not stack:\n        return \"Underflow\"\n    return stack.pop()\n\ns = []\npush(s, 10)\npush(s, 20)\npush(s, 30)\nprint(\"Popped:\", pop_item(s))\nprint(\"Remaining:\", s)",
            walkthrough = listOf(
                CodeWalkthroughLine("stack.append(item)", "Adds the new item to the top (end) of the stack in O(1).", "स्टैक के शीर्ष (top) पर नया आइटम जोड़ता है।", "Top of stack par item push karta hai."),
                CodeWalkthroughLine("if not stack: return \"Underflow\"", "Prevents IndexError when popping an empty stack.", "खाली स्टैक से पॉप करने पर अंडरफ़्लो संभालता है।", "Empty stack hone par Underflow handle karta hai.")
            ),
            testCases = listOf(
                AssessmentTestCase(
                    label = "Pops 30 first (LIFO) and leaves [10, 20]",
                    expectedOutputContains = listOf("Popped: 30", "[10, 20]")
                ),
                AssessmentTestCase(
                    label = "Handles empty stack underflow",
                    appendedPythonCheck = "\nempty_s = []\nassert pop_item(empty_s) == 'Underflow'\nprint('STACK_OK')",
                    expectedOutputContains = listOf("STACK_OK")
                )
            ),
            mcq = LessonMcq(
                questionEn = "Which real-world action uses a Stack (LIFO)?",
                questionHi = "इनमें से कौन सा कार्य Stack (LIFO) का उपयोग करता है?",
                questionHinglish = "Inmein se kaunsa example Stack (LIFO) use karta hai?",
                options = listOf("Printer job queue", "Editor Undo history", "Ticket counter line", "CPU round-robin"),
                correctIndex = 1,
                explanationEn = "Undo reverses the most recently performed edit first — classic LIFO."
            ),
            vivaQuestions = listOf(
                VivaQa("What is Stack Underflow?", "Attempting to pop an element from an already empty stack.")
            )
        ),

        // ==================== SQL LAB TRACK (REAL SQLITE EXECUTION) ====================
        CurriculumLesson(
            id = "sql_select_where",
            track = CurriculumTrack.SQL,
            unitTitle = "SQL Lab · Querying Tables",
            number = 1,
            title = "SELECT, WHERE & ORDER BY",
            difficulty = "Class XII / SQL",
            xpReward = 35,
            fileName = "lesson_sql_1.sql",
            verificationKind = VerificationKind.SQL_EXECUTION,
            summaryEn = "Filter rows with WHERE and sort results using ORDER BY DESC. Executed on PyStudio's real on-device SQLite engine (syntax aligns with Class XII MySQL syllabus).",
            summaryHi = "WHERE से पंक्तियाँ फ़िल्टर करें और ORDER BY DESC से क्रमबद्ध करें। यह असली ऑन-डिवाइस SQLite इंजन पर चलता है।",
            summaryHinglish = "Real SQLite database par SELECT, WHERE aur ORDER BY query run karo — CBSE SQL syllabus ke bilkul saath.",
            hint = "Select name and marks from students where marks >= 85 ordered by marks DESC.",
            starterCode = "SELECT name, marks\nFROM students\nWHERE marks >= 85\nORDER BY marks DESC;",
            solutionCode = "SELECT name, marks\nFROM students\nWHERE marks >= 85\nORDER BY marks DESC;",
            walkthrough = listOf(
                CodeWalkthroughLine("SELECT name, marks", "Chooses only the name and marks columns.", "केवल name और marks कॉलम चुनता है।", "Sirf name aur marks columns select karta hai."),
                CodeWalkthroughLine("WHERE marks >= 85", "Keeps only students scoring 85 or above.", "85 या अधिक अंक वाले छात्रों को फ़िल्टर करता है।", "85+ marks wale students filter karta hai."),
                CodeWalkthroughLine("ORDER BY marks DESC;", "Sorts highest marks first.", "अधिकतम अंक पहले दिखाता है।", "Descending order mein highest marks upar dikhata hai.")
            ),
            testCases = listOf(
                AssessmentTestCase(
                    label = "Returns students with marks >= 85 sorted descending",
                    sqlSeedStatements = listOf(
                        "CREATE TABLE students (roll INT PRIMARY KEY, name TEXT, stream TEXT, marks INT);",
                        "INSERT INTO students VALUES (1, 'Aarav', 'CS', 88), (2, 'Diya', 'CS', 96), (3, 'Kabir', 'Math', 74), (4, 'Meera', 'CS', 91);"
                    ),
                    expectedOutputContains = listOf("Diya", "96", "Meera", "91", "Aarav", "88")
                )
            ),
            mcq = LessonMcq(
                questionEn = "Which SQL clause filters rows BEFORE grouping?",
                questionHi = "कौन सा SQL क्लॉज़ ग्रुपिंग से पहले पंक्तियों को फ़िल्टर करता है?",
                questionHinglish = "Grouping se pehle rows filter karne ke liye kaunsa SQL clause use hota hai?",
                options = listOf("HAVING", "WHERE", "ORDER BY", "GROUP BY"),
                correctIndex = 1,
                explanationEn = "WHERE filters individual rows; HAVING filters aggregated groups."
            ),
            vivaQuestions = listOf(
                VivaQa("Difference between WHERE and HAVING?", "WHERE filters raw table rows before GROUP BY; HAVING filters grouped aggregate results like COUNT(*) or AVG().")
            )
        ),
        CurriculumLesson(
            id = "sql_group_by",
            track = CurriculumTrack.SQL,
            unitTitle = "SQL Lab · Aggregation",
            number = 2,
            title = "GROUP BY, COUNT & AVG Aggregates",
            difficulty = "Class XII / SQL",
            xpReward = 40,
            fileName = "lesson_sql_2.sql",
            verificationKind = VerificationKind.SQL_EXECUTION,
            summaryEn = "Summarize table data by category using GROUP BY together with aggregate functions COUNT(*), MAX(), and AVG().",
            summaryHi = "GROUP BY के साथ COUNT(*) और AVG() का उपयोग करके डेटा का सारांश निकालें।",
            summaryHinglish = "Stream-wise students count aur average marks nikalne ke liye GROUP BY use karo.",
            hint = "Group by stream and select stream, COUNT(*), and AVG(marks).",
            starterCode = "SELECT stream, COUNT(*) AS total, ROUND(AVG(marks), 1) AS avg_marks\nFROM students\nGROUP BY stream\nORDER BY avg_marks DESC;",
            solutionCode = "SELECT stream, COUNT(*) AS total, ROUND(AVG(marks), 1) AS avg_marks\nFROM students\nGROUP BY stream\nORDER BY avg_marks DESC;",
            walkthrough = listOf(
                CodeWalkthroughLine("COUNT(*) AS total", "Counts all rows in each group.", "प्रत्येक समूह की पंक्तियाँ गिनता है।", "Har group ke rows count karta hai."),
                CodeWalkthroughLine("GROUP BY stream", "Combines rows sharing the same stream.", "समान stream वाली पंक्तियों को एक समूह में रखता है।", "Same stream wale students ko group karta hai.")
            ),
            testCases = listOf(
                AssessmentTestCase(
                    label = "Groups CS and Math streams with counts",
                    sqlSeedStatements = listOf(
                        "CREATE TABLE students (roll INT PRIMARY KEY, name TEXT, stream TEXT, marks INT);",
                        "INSERT INTO students VALUES (1, 'Aarav', 'CS', 90), (2, 'Diya', 'CS', 96), (3, 'Kabir', 'Math', 80);"
                    ),
                    expectedOutputContains = listOf("CS", "2", "93.0", "Math", "80.0")
                )
            ),
            mcq = LessonMcq(
                questionEn = "Which aggregate function ignores NULL values when counting a column?",
                questionHi = "कौन सा फ़ंक्शन कॉलम गिनते समय NULL मानों को छोड़ देता है?",
                questionHinglish = "Kaunsa function column count karte time NULL values skip kar deta hai?",
                options = listOf("COUNT(*)", "COUNT(column_name)", "SUM(*)", "TOTAL()"),
                correctIndex = 1,
                explanationEn = "COUNT(*) counts every row including NULLs, whereas COUNT(col) counts only non-NULL values."
            ),
            vivaQuestions = listOf(
                VivaQa("What is a Primary Key?", "A column (or combination of columns) that uniquely identifies every row and cannot contain NULL values.")
            )
        ),

        // ==================== HTML5 TRACK ====================
        CurriculumLesson(
            id = "html_semantic",
            track = CurriculumTrack.HTML5,
            unitTitle = "HTML5 · Semantic Foundations",
            number = 1,
            title = "Semantic HTML5 Structure",
            difficulty = "Beginner",
            xpReward = 25,
            fileName = "lesson_html_1.html",
            verificationKind = VerificationKind.WEB_STRUCTURE,
            summaryEn = "Use meaningful tags like <header>, <main>, <article>, and <footer> so screen readers and browsers understand document structure.",
            summaryHi = "<header>, <main>, <article> और <footer> जैसे सिमेंटिक टैग्स से सुलभ HTML5 पेज बनाएँ।",
            summaryHinglish = "Sirf <div> ki jagah semantic tags <header>, <main>, <h1> use karo clean structure ke liye.",
            hint = "Include <header>, </header>, <main>, </main>, and <h1>.",
            starterCode = "<header>\n  <h1>PyStudio Web</h1>\n</header>\n<main>\n  <p>Semantic HTML5 builds accessible apps.</p>\n</main>",
            solutionCode = "<header>\n  <h1>PyStudio Web</h1>\n</header>\n<main>\n  <p>Semantic HTML5 builds accessible apps.</p>\n</main>",
            walkthrough = listOf(
                CodeWalkthroughLine("<header>...</header>", "Defines the introductory landmark banner.", "पेज का शीर्ष बैनर परिभाषित करता है।", "Page ka top header section define karta hai."),
                CodeWalkthroughLine("<main>...</main>", "Wraps the primary unique content of the page.", "पेज की मुख्य सामग्री को समेटता है।", "Main page content wrap karta hai.")
            ),
            testCases = listOf(
                AssessmentTestCase(
                    label = "Valid semantic header, main, and heading tags",
                    requiredWebPatterns = listOf("<header>", "</header>", "<main>", "</main>", "<h1>", "</h1>")
                )
            ),
            mcq = LessonMcq(
                questionEn = "Which HTML5 tag best represents the primary content area of a page?",
                questionHi = "पेज के मुख्य कंटेंट क्षेत्र के लिए कौन सा HTML5 टैग सबसे उपयुक्त है?",
                questionHinglish = "Page ke primary content ke liye best HTML5 tag kaunsa hai?",
                options = listOf("<div>", "<main>", "<span>", "<bold>"),
                correctIndex = 1,
                explanationEn = "<main> identifies the dominant content of the document for accessibility landmarks."
            ),
            vivaQuestions = listOf(
                VivaQa("Why prefer semantic HTML over generic divs?", "Better accessibility for screen readers, clearer SEO structure, and easier maintenance.")
            )
        ),
        CurriculumLesson(
            id = "html_accessible_img",
            track = CurriculumTrack.HTML5,
            unitTitle = "HTML5 · Forms & Media",
            number = 2,
            title = "Accessible Images & Forms",
            difficulty = "Beginner",
            xpReward = 30,
            fileName = "lesson_html_2.html",
            verificationKind = VerificationKind.WEB_STRUCTURE,
            summaryEn = "Always include descriptive alt text on <img> elements and explicit type/label attributes on form inputs.",
            summaryHi = "<img> पर हमेशा alt एट्रिब्यूट और <input> के साथ type व label जोड़ें।",
            summaryHinglish = "<img> mein alt attribute aur <input> mein type & required zaroor add karo.",
            hint = "Include <img with src and alt, plus <input with type=.",
            starterCode = "<figure>\n  <img src=\"logo.png\" alt=\"PyStudio emblem\" loading=\"lazy\" />\n</figure>\n<input type=\"email\" placeholder=\"student@school.edu\" required />",
            solutionCode = "<figure>\n  <img src=\"logo.png\" alt=\"PyStudio emblem\" loading=\"lazy\" />\n</figure>\n<input type=\"email\" placeholder=\"student@school.edu\" required />",
            walkthrough = listOf(
                CodeWalkthroughLine("alt=\"PyStudio emblem\"", "Describes the image if it fails to load or for screen readers.", "इमेज लोड न होने पर या स्क्रीन रीडर के लिए विवरण देता है।", "Screen readers aur fallback ke liye description deta hai."),
                CodeWalkthroughLine("type=\"email\" required", "Triggers native browser email validation.", "ब्राउज़र में ईमेल वैलिडेशन चालू करता है।", "Built-in email format check enable karta hai.")
            ),
            testCases = listOf(
                AssessmentTestCase(
                    label = "Accessible image and typed input",
                    requiredWebPatterns = listOf("<img", "alt=", "<input", "type=")
                )
            ),
            mcq = LessonMcq(
                questionEn = "Which attribute provides alternative text for an <img> element?",
                questionHi = "<img> के लिए वैकल्पिक टेक्स्ट कौन सा एट्रिब्यूट देता है?",
                questionHinglish = "<img> ke liye alternative text kaunsa attribute deta hai?",
                options = listOf("title", "alt", "caption", "aria-img"),
                correctIndex = 1,
                explanationEn = "The alt attribute supplies accessible text alternatives for images."
            ),
            vivaQuestions = listOf(
                VivaQa("What does loading=\"lazy\" do on an image?", "Defers loading off-screen images until the user scrolls near them.")
            )
        ),

        // ==================== CSS3 TRACK ====================
        CurriculumLesson(
            id = "css_flexbox",
            track = CurriculumTrack.CSS3,
            unitTitle = "CSS3 · Modern Layouts",
            number = 1,
            title = "Flexbox Alignment Mastery",
            difficulty = "Beginner",
            xpReward = 30,
            fileName = "lesson_css_1.css",
            verificationKind = VerificationKind.WEB_STRUCTURE,
            summaryEn = "Flexbox arranges items along one axis cleanly with display: flex, justify-content, align-items, and gap.",
            summaryHi = "Flexbox में display: flex, justify-content और gap से एलिमेंट्स आसानी से संरेखित होते हैं।",
            summaryHinglish = "Toolbar aur cards ko align karne ke liye display: flex, justify-content aur align-items use karo.",
            hint = "Include display: flex, justify-content, and align-items.",
            starterCode = ".toolbar {\n  display: flex;\n  justify-content: space-between;\n  align-items: center;\n  gap: 12px;\n}",
            solutionCode = ".toolbar {\n  display: flex;\n  justify-content: space-between;\n  align-items: center;\n  gap: 12px;\n}",
            walkthrough = listOf(
                CodeWalkthroughLine("display: flex;", "Turns the container into a flex formatting context.", "कंटेनर को Flexbox लेआउट में बदलता है।", "Container ko flex layout mein convert karta hai."),
                CodeWalkthroughLine("justify-content: space-between;", "Pushes first and last items to opposite edges.", "आइटम्स के बीच बराबर स्थान बाँटता है।", "Items ke beech equal spacing distribute karta hai.")
            ),
            testCases = listOf(
                AssessmentTestCase(
                    label = "Valid Flexbox rule properties",
                    requiredWebPatterns = listOf("display:", "flex", "justify-content:", "align-items:")
                )
            ),
            mcq = LessonMcq(
                questionEn = "Which property aligns flex items along the cross axis?",
                questionHi = "कौन सी प्रॉपर्टी फ्लेक्स आइटम्स को क्रॉस एक्सिस पर संरेखित करती है?",
                questionHinglish = "Cross axis alignment ke liye kaunsi Flexbox property hoti hai?",
                options = listOf("justify-content", "align-items", "flex-grow", "order"),
                correctIndex = 1,
                explanationEn = "justify-content aligns along the main axis; align-items aligns along the cross axis."
            ),
            vivaQuestions = listOf(
                VivaQa("When should you choose CSS Grid over Flexbox?", "Use Flexbox for 1D rows/columns and CSS Grid for 2D row-and-column layouts.")
            )
        ),
        CurriculumLesson(
            id = "css_grid_responsive",
            track = CurriculumTrack.CSS3,
            unitTitle = "CSS3 · Modern Layouts",
            number = 2,
            title = "Responsive CSS Grid",
            difficulty = "Intermediate",
            xpReward = 35,
            fileName = "lesson_css_2.css",
            verificationKind = VerificationKind.WEB_STRUCTURE,
            summaryEn = "Create responsive multi-column grids without media queries using repeat(auto-fit, minmax(220px, 1fr)).",
            summaryHi = "grid-template-columns और auto-fit से बिना मीडिया क्वेरी के रिस्पॉन्सिव ग्रिड बनाएँ।",
            summaryHinglish = "display: grid aur grid-template-columns se har screen size par fit hone wale cards banao.",
            hint = "Include display: grid and grid-template-columns.",
            starterCode = ".cards {\n  display: grid;\n  grid-template-columns: repeat(auto-fit, minmax(220px, 1fr));\n  gap: 16px;\n}",
            solutionCode = ".cards {\n  display: grid;\n  grid-template-columns: repeat(auto-fit, minmax(220px, 1fr));\n  gap: 16px;\n}",
            walkthrough = listOf(
                CodeWalkthroughLine("grid-template-columns: repeat(auto-fit, minmax(220px, 1fr));", "Automatically fits as many 220px+ columns as available width allows.", "स्क्रीन की चौड़ाई के अनुसार कॉलम स्वतः समायोजित करता है।", "Screen width ke hisaab se automatic columns adjust karta hai.")
            ),
            testCases = listOf(
                AssessmentTestCase(
                    label = "Valid responsive CSS Grid",
                    requiredWebPatterns = listOf("display:", "grid", "grid-template-columns:")
                )
            ),
            mcq = LessonMcq(
                questionEn = "What does the '1fr' unit mean in CSS Grid?",
                questionHi = "CSS Grid में '1fr' इकाई का क्या अर्थ है?",
                questionHinglish = "CSS Grid mein '1fr' unit ka kya matlab hota hai?",
                options = listOf("1 frame per second", "1 fraction of available space", "1 fixed rem", "1 full row"),
                correctIndex = 1,
                explanationEn = "fr represents a fractional unit of the remaining free space in the grid container."
            ),
            vivaQuestions = listOf(
                VivaQa("What is the CSS Box Model?", "Content, Padding, Border, and Margin surrounding every HTML element.")
            )
        ),

        // ==================== JAVASCRIPT TRACK ====================
        CurriculumLesson(
            id = "js_dom_events",
            track = CurriculumTrack.JAVASCRIPT,
            unitTitle = "JavaScript ES6+ · Interactivity",
            number = 1,
            title = "DOM Selection & Event Listeners",
            difficulty = "Beginner",
            xpReward = 30,
            fileName = "lesson_js_1.js",
            verificationKind = VerificationKind.WEB_STRUCTURE,
            summaryEn = "Select page elements using document.querySelector and attach event handlers with addEventListener.",
            summaryHi = "document.querySelector से एलिमेंट चुनें और addEventListener से क्लिक इवेंट हैंडल करें।",
            summaryHinglish = "querySelector se button select karo aur addEventListener('click', ...) lagao.",
            hint = "Include querySelector, addEventListener, and console.log.",
            starterCode = "const btn = document.querySelector('#run-btn');\nbtn.addEventListener('click', () => {\n  console.log('Button clicked!');\n});",
            solutionCode = "const btn = document.querySelector('#run-btn');\nbtn.addEventListener('click', () => {\n  console.log('Button clicked!');\n});",
            walkthrough = listOf(
                CodeWalkthroughLine("const btn = document.querySelector('#run-btn');", "Finds the first element matching CSS selector #run-btn.", "#run-btn वाला पहला DOM एलिमेंट खोजता है।", "CSS selector se button element find karta hai."),
                CodeWalkthroughLine("btn.addEventListener('click', () => { ... });", "Runs the arrow callback whenever the button is clicked.", "क्लिक होने पर कॉलबैक फ़ंक्शन चलाता है।", "Button click par arrow function run karta hai.")
            ),
            testCases = listOf(
                AssessmentTestCase(
                    label = "Uses querySelector and addEventListener",
                    requiredWebPatterns = listOf("querySelector", "addEventListener", "console.log")
                )
            ),
            mcq = LessonMcq(
                questionEn = "Which keyword declares a block-scoped variable that cannot be reassigned?",
                questionHi = "कौन सा कीवर्ड ऐसा ब्लॉक-स्कोप वेरिएबल बनाता है जिसे दोबारा असाइन नहीं किया जा सकता?",
                questionHinglish = "Reassign na hone wala block-scoped variable kis keyword se declare hota hai?",
                options = listOf("var", "let", "const", "static"),
                correctIndex = 2,
                explanationEn = "const creates a read-only block-scoped binding."
            ),
            vivaQuestions = listOf(
                VivaQa("Difference between == and === in JavaScript?", "== performs type coercion before comparing; === checks both value and type strictly.")
            )
        ),
        CurriculumLesson(
            id = "js_async_fetch",
            track = CurriculumTrack.JAVASCRIPT,
            unitTitle = "JavaScript ES6+ · Async",
            number = 2,
            title = "Async / Await & Fetch API",
            difficulty = "Intermediate",
            xpReward = 40,
            fileName = "lesson_js_2.js",
            verificationKind = VerificationKind.WEB_STRUCTURE,
            summaryEn = "Write readable asynchronous code using async/await and parse HTTP responses with response.json().",
            summaryHi = "async/await और fetch() से नेटवर्क से JSON डेटा साफ़ तरीके से लोड करें।",
            summaryHinglish = "async function banao, await fetch() call karo aur await res.json() parse karo.",
            hint = "Include async, await, fetch(, and .json().",
            starterCode = "async function loadTodos() {\n  const res = await fetch('/data.json');\n  const data = await res.json();\n  console.log(data);\n}",
            solutionCode = "async function loadTodos() {\n  const res = await fetch('/data.json');\n  const data = await res.json();\n  console.log(data);\n}",
            walkthrough = listOf(
                CodeWalkthroughLine("const res = await fetch('/data.json');", "Awaits the HTTP Response promise without blocking the UI.", "UI को रोके बिना नेटवर्क उत्तर की प्रतीक्षा करता है।", "Non-blocking tarike se response aane ka wait karta hai.")
            ),
            testCases = listOf(
                AssessmentTestCase(
                    label = "Valid async/await fetch flow",
                    requiredWebPatterns = listOf("async", "await", "fetch(", ".json()")
                )
            ),
            mcq = LessonMcq(
                questionEn = "What does an async function always return?",
                questionHi = "एक async फ़ंक्शन हमेशा क्या लौटाता है?",
                questionHinglish = "async function hamesha kya return karta hai?",
                options = listOf("A String", "A Promise", "An Array", "undefined"),
                correctIndex = 1,
                explanationEn = "Even if you return a plain value, an async function wraps it in a resolved Promise."
            ),
            vivaQuestions = listOf(
                VivaQa("How do you catch errors in async/await code?", "Wrap awaited calls inside a try { ... } catch (err) { ... } block.")
            )
        ),

        // ==================== CS FUNDAMENTALS TRACK ====================
        CurriculumLesson(
            id = "cs_boolean_gates",
            track = CurriculumTrack.CS_FUNDAMENTALS,
            unitTitle = "CS Core · Boolean Logic",
            number = 1,
            title = "Truth Tables & De Morgan's Laws",
            difficulty = "Core CS",
            xpReward = 35,
            fileName = "cs_demorgan.py",
            verificationKind = VerificationKind.PYTHON_EXECUTION,
            summaryEn = "Verify De Morgan's Law: not (A and B) == (not A) or (not B) across every boolean input pair programmatically.",
            summaryHi = "डी मॉर्गन के नियम not (A and B) == (not A) or (not B) को सत्य सारणी से सिद्ध करें।",
            summaryHinglish = "Python loop se truth table print karke De Morgan's Law prove karo.",
            hint = "Verify not (a and b) == ((not a) or (not b)) for all 4 combinations.",
            starterCode = "all_valid = True\nfor a in (False, True):\n    for b in (False, True):\n        lhs = not (a and b)\n        rhs = (not a) or (not b)\n        print(a, b, \"->\", lhs == rhs)\n        all_valid = all_valid and (lhs == rhs)\nprint(\"De Morgan Verified:\", all_valid)",
            solutionCode = "all_valid = True\nfor a in (False, True):\n    for b in (False, True):\n        lhs = not (a and b)\n        rhs = (not a) or (not b)\n        print(a, b, \"->\", lhs == rhs)\n        all_valid = all_valid and (lhs == rhs)\nprint(\"De Morgan Verified:\", all_valid)",
            walkthrough = listOf(
                CodeWalkthroughLine("lhs = not (a and b)", "NAND gate output.", "NAND गेट का आउटपुट।", "NAND gate ki value nikalta hai."),
                CodeWalkthroughLine("rhs = (not a) or (not b)", "OR of inverted inputs — identical by De Morgan's Law.", "उल्टे इनपुट का OR — डी मॉर्गन नियम के बराबर।", "De Morgan law ke hisaab se bilkul barabar aata hai.")
            ),
            testCases = listOf(
                AssessmentTestCase(
                    label = "Proves De Morgan's Law for all 4 rows",
                    expectedOutputContains = listOf("De Morgan Verified: True")
                )
            ),
            mcq = LessonMcq(
                questionEn = "Which logic gates are called Universal Gates?",
                questionHi = "किन लॉजिक गेट्स को यूनिवर्सल गेट कहा जाता है?",
                questionHinglish = "Kaun se gates ko Universal Gates kehte hain?",
                options = listOf("AND & OR", "NAND & NOR", "XOR & NOT", "AND & NOT"),
                correctIndex = 1,
                explanationEn = "Any boolean function can be constructed using only NAND gates or only NOR gates."
            ),
            vivaQuestions = listOf(
                VivaQa("State both of De Morgan's Theorems.", "1) (A·B)' = A' + B'   2) (A + B)' = A' · B'")
            )
        ),

        // ==================== GIT & APIS TRACK ====================
        CurriculumLesson(
            id = "git_json_api",
            track = CurriculumTrack.GIT_APIS,
            unitTitle = "Developer Tooling · JSON & HTTP",
            number = 1,
            title = "Parsing JSON API Payloads",
            difficulty = "Practical",
            xpReward = 35,
            fileName = "api_json_parse.py",
            verificationKind = VerificationKind.PYTHON_EXECUTION,
            summaryEn = "REST APIs exchange JSON payloads. Use Python's built-in json.loads() to parse API responses and extract fields safely.",
            summaryHi = "REST APIs JSON डेटा भेजती हैं। Python के json.loads() से रिस्पॉन्स पार्स करें।",
            summaryHinglish = "Real APIs JSON bhejti hain — json.loads() se string ko Python dict mein convert karke read karo.",
            hint = "Parse the JSON string with json.loads() and print status and project name.",
            starterCode = "import json\npayload = '{\"status\": 200, \"repo\": \"PyStudio\", \"stars\": 42}'\ndata = json.loads(payload)\nprint(f\"HTTP {data['status']} - {data['repo']} ({data['stars']})\")",
            solutionCode = "import json\npayload = '{\"status\": 200, \"repo\": \"PyStudio\", \"stars\": 42}'\ndata = json.loads(payload)\nprint(f\"HTTP {data['status']} - {data['repo']} ({data['stars']})\")",
            walkthrough = listOf(
                CodeWalkthroughLine("data = json.loads(payload)", "Converts a JSON string into a Python dictionary.", "JSON स्ट्रिंग को Python डिक्शनरी में बदलता है।", "JSON text ko Python dict banata hai.")
            ),
            testCases = listOf(
                AssessmentTestCase(
                    label = "Parses JSON payload accurately",
                    expectedOutputContains = listOf("HTTP 200 - PyStudio (42)")
                )
            ),
            mcq = LessonMcq(
                questionEn = "Which HTTP status code indicates a resource was not found?",
                questionHi = "कौन सा HTTP स्टेटस कोड दर्शाता है कि संसाधन नहीं मिला?",
                questionHinglish = "Resource not found ke liye kaunsa HTTP status code hota hai?",
                options = listOf("200", "201", "404", "500"),
                correctIndex = 2,
                explanationEn = "404 Not Found means the requested URL does not match any resource."
            ),
            vivaQuestions = listOf(
                VivaQa("Difference between git commit and git push?", "git commit saves a snapshot to your local repository; git push uploads local commits to a remote server.")
            )
        ),

        // ==================== DSA TRACK ====================
        CurriculumLesson(
            id = "dsa_binary_search",
            track = CurriculumTrack.DSA,
            unitTitle = "DSA · Searching Algorithms",
            number = 1,
            title = "Binary Search in O(log n)",
            difficulty = "Intermediate",
            xpReward = 45,
            fileName = "dsa_binary_search.py",
            verificationKind = VerificationKind.PYTHON_EXECUTION,
            summaryEn = "Binary search halves the sorted search range on every step, locating targets in O(log n) time instead of O(n).",
            summaryHi = "बाइनरी सर्च सॉर्टेड लिस्ट को हर चरण में आधा करके O(log n) समय में मान खोजती है।",
            summaryHinglish = "Sorted list par binary search implement karo jo har step mein range aadhi kar de.",
            hint = "Return the index of target in arr, or -1 if not present.",
            starterCode = "def binary_search(arr, target):\n    low, high = 0, len(arr) - 1\n    while low <= high:\n        mid = (low + high) // 2\n        if arr[mid] == target:\n            return mid\n        elif arr[mid] < target:\n            low = mid + 1\n        else:\n            high = mid - 1\n    return -1\n\ndata = [4, 12, 19, 27, 42, 65]\nprint(\"Index of 42:\", binary_search(data, 42))",
            solutionCode = "def binary_search(arr, target):\n    low, high = 0, len(arr) - 1\n    while low <= high:\n        mid = (low + high) // 2\n        if arr[mid] == target:\n            return mid\n        elif arr[mid] < target:\n            low = mid + 1\n        else:\n            high = mid - 1\n    return -1\n\ndata = [4, 12, 19, 27, 42, 65]\nprint(\"Index of 42:\", binary_search(data, 42))",
            walkthrough = listOf(
                CodeWalkthroughLine("mid = (low + high) // 2", "Computes middle index of active window.", "वर्तमान सीमा का मध्य इंडेक्स निकालता है।", "Active range ka middle index nikalta hai."),
                CodeWalkthroughLine("if arr[mid] < target: low = mid + 1", "Discards left half because array is sorted.", "बायाँ आधा भाग छोड़ देता है क्योंकि लिस्ट सॉर्टेड है।", "Sorted hone ki wajah se left half discard kar deta hai.")
            ),
            testCases = listOf(
                AssessmentTestCase(
                    label = "Finds 42 at index 4",
                    expectedOutputContains = listOf("4")
                ),
                AssessmentTestCase(
                    label = "Returns -1 when target missing and finds edge items",
                    appendedPythonCheck = "\nassert binary_search([1, 3, 5, 7], 1) == 0\nassert binary_search([1, 3, 5, 7], 9) == -1\nprint('BS_OK')",
                    expectedOutputContains = listOf("BS_OK")
                )
            ),
            mcq = LessonMcq(
                questionEn = "What prerequisite must an array satisfy before using Binary Search?",
                questionHi = "बाइनरी सर्च चलाने से पहले एरे की क्या शर्त होती है?",
                questionHinglish = "Binary Search chalane ke liye array ka kaisa hona zaroori hai?",
                options = listOf("Contains only positive numbers", "Must be sorted", "Even length", "No duplicate digits"),
                correctIndex = 1,
                explanationEn = "Binary Search relies on sorted ordering to discard half the search space each iteration."
            ),
            vivaQuestions = listOf(
                VivaQa("What is the worst-case time complexity of Binary Search?", "O(log n), compared to O(n) for Linear Search.")
            )
        ),
        CurriculumLesson(
            id = "dsa_bubble_sort",
            track = CurriculumTrack.DSA,
            unitTitle = "DSA · Sorting Algorithms",
            number = 2,
            title = "Bubble Sort with Early Exit",
            difficulty = "Intermediate",
            xpReward = 45,
            fileName = "dsa_bubble_sort.py",
            verificationKind = VerificationKind.PYTHON_EXECUTION,
            summaryEn = "Bubble Sort repeatedly compares adjacent elements and swaps out-of-order pairs. Adding a swapped flag achieves O(n) best-case performance on already sorted lists.",
            summaryHi = "बबल सॉर्ट पास-पास के तत्वों की तुलना कर उन्हें स्वैप करता है।",
            summaryHinglish = "Adjacent elements compare karke swap karo aur swapped flag se already-sorted list par early exit karo.",
            hint = "Implement bubble_sort(nums) returning a sorted list.",
            starterCode = "def bubble_sort(nums):\n    arr = list(nums)\n    n = len(arr)\n    for i in range(n):\n        swapped = False\n        for j in range(0, n - i - 1):\n            if arr[j] > arr[j + 1]:\n                arr[j], arr[j + 1] = arr[j + 1], arr[j]\n                swapped = True\n        if not swapped:\n            break\n    return arr\n\nprint(bubble_sort([64, 25, 12, 22, 11]))",
            solutionCode = "def bubble_sort(nums):\n    arr = list(nums)\n    n = len(arr)\n    for i in range(n):\n        swapped = False\n        for j in range(0, n - i - 1):\n            if arr[j] > arr[j + 1]:\n                arr[j], arr[j + 1] = arr[j + 1], arr[j]\n                swapped = True\n        if not swapped:\n            break\n    return arr\n\nprint(bubble_sort([64, 25, 12, 22, 11]))",
            walkthrough = listOf(
                CodeWalkthroughLine("arr[j], arr[j + 1] = arr[j + 1], arr[j]", "Python tuple unpacking swaps two elements cleanly.", "Python टपल अनपैकिंग से दोनों मान बदलता है।", "Single line mein dono values swap kar deta hai.")
            ),
            testCases = listOf(
                AssessmentTestCase(
                    label = "Sorts [64, 25, 12, 22, 11]",
                    expectedOutputContains = listOf("[11, 12, 22, 25, 64]")
                ),
                AssessmentTestCase(
                    label = "Handles reverse-sorted and empty lists",
                    appendedPythonCheck = "\nassert bubble_sort([3, 2, 1]) == [1, 2, 3]\nassert bubble_sort([]) == []\nprint('SORT_OK')",
                    expectedOutputContains = listOf("SORT_OK")
                )
            ),
            mcq = LessonMcq(
                questionEn = "What is the worst-case time complexity of Bubble Sort?",
                questionHi = "बबल सॉर्ट की सबसे खराब समय जटिलता क्या है?",
                questionHinglish = "Bubble Sort ki worst-case time complexity kya hoti hai?",
                options = listOf("O(1)", "O(log n)", "O(n)", "O(n^2)"),
                correctIndex = 3,
                explanationEn = "Nested loops perform up to n*(n-1)/2 comparisons -> O(n^2)."
            ),
            vivaQuestions = listOf(
                VivaQa("Is Bubble Sort a stable sorting algorithm?", "Yes, equal elements preserve their relative input order because swaps occur only on strict >.")
            )
        ),
        CurriculumLesson(
            id = "py_understanding_print",
            track = CurriculumTrack.PYTHON,
            unitTitle = "Unit 1 · Absolute Beginner",
            number = 10,
            title = "Understanding print() & Text",
            difficulty = "Beginner",
            xpReward = 20,
            fileName = "print_basics.py",
            verificationKind = VerificationKind.PYTHON_EXECUTION,
            summaryEn = "The print() function displays text on the screen. Text inside quotes is called a string. You can print multiple lines by calling print() on separate lines.",
            summaryHi = "print() फ़ंक्शन स्क्रीन पर टेक्स्ट दिखाता है। कोट्स के अंदर लिखा टेक्स्ट स्ट्रिंग कहलाता है।",
            summaryHinglish = "print() screen par text dikhata hai. Quotes ke andar likha text string hota hai.",
            hint = "Use two print() statements to print Python and Fun on separate lines.",
            starterCode = "print(\"Python\")\nprint(\"Fun\")",
            solutionCode = "print(\"Python\")\nprint(\"Fun\")",
            walkthrough = listOf(
                CodeWalkthroughLine("print(\"Python\")", "Prints the word Python and moves to a new line.", "Python शब्द प्रिंट करता है और नई लाइन पर जाता है।", "Python print karke next line par jata hai.")
            ),
            testCases = listOf(
                AssessmentTestCase(
                    label = "Prints Python and Fun",
                    expectedExactTrimmed = "Python\nFun"
                )
            ),
            mcq = LessonMcq(
                questionEn = "What must surround text inside print()?",
                questionHi = "print() के अंदर टेक्स्ट के चारों ओर क्या होना चाहिए?",
                questionHinglish = "print() ke andar text ke dono taraf kya hona chahiye?",
                options = listOf("Square brackets []", "Quotes \" \" or ' '", "Curly braces {}", "Parentheses only"),
                correctIndex = 1,
                explanationEn = "Text literals (strings) in Python must be enclosed in single or double quotes."
            ),
            vivaQuestions = listOf(
                VivaQa("What does print() return?", "print() displays output and returns None.")
            )
        ),
        CurriculumLesson(
            id = "py_comments_and_readability",
            track = CurriculumTrack.PYTHON,
            unitTitle = "Unit 1 · Absolute Beginner",
            number = 11,
            title = "Comments & Clean Code",
            difficulty = "Beginner",
            xpReward = 20,
            fileName = "comments_demo.py",
            verificationKind = VerificationKind.PYTHON_EXECUTION,
            summaryEn = "Comments start with # and are ignored by Python. Developers use comments to explain why code exists so classmates and teachers can read it easily.",
            summaryHi = "Python में # से शुरू होने वाली लाइन कमेंट होती है जिसे कंप्यूटर अनदेखा करता है।",
            summaryHinglish = "Python mein # se start hone wali line comment hoti hai, jo sirf humans ke samajhne ke liye hoti hai.",
            hint = "Add a # comment above print(\"Clean Code\").",
            starterCode = "# Greeting message\nprint(\"Clean Code\")",
            solutionCode = "# Greeting message\nprint(\"Clean Code\")",
            walkthrough = listOf(
                CodeWalkthroughLine("# Greeting message", "Ignored by the Python interpreter.", "Python इसे अनदेखा करता है।", "Interpreter is line ko skip karta hai.")
            ),
            testCases = listOf(
                AssessmentTestCase(
                    label = "Prints Clean Code while ignoring comments",
                    expectedExactTrimmed = "Clean Code"
                )
            ),
            mcq = LessonMcq(
                questionEn = "Which symbol starts a single-line comment in Python?",
                questionHi = "Python में सिंगल-लाइन कमेंट किस चिह्न से शुरू होता है?",
                questionHinglish = "Python mein single-line comment kis symbol se start hota hai?",
                options = listOf("//", "/*", "#", "--"),
                correctIndex = 2,
                explanationEn = "Python uses # for single-line comments."
            ),
            vivaQuestions = listOf(
                VivaQa("Do comments slow down Python programs?", "No, comments are ignored during parsing/execution.")
            )
        ),
        CurriculumLesson(
            id = "py_tuples_immutability",
            track = CurriculumTrack.PYTHON,
            unitTitle = "Unit 3 · Collections",
            number = 12,
            title = "Tuples & Immutability",
            difficulty = "Beginner",
            xpReward = 30,
            fileName = "tuples_demo.py",
            verificationKind = VerificationKind.PYTHON_EXECUTION,
            summaryEn = "A tuple stores an ordered sequence of items in parentheses (). Unlike lists, tuples are immutable — once created, their elements cannot be changed.",
            summaryHi = "टपल () में मानों का क्रमबद्ध समूह रखता है। लिस्ट के विपरीत, टपल को बदला नहीं जा सकता (immutable)।",
            summaryHinglish = "Tuple () mein ordered items rakhta hai aur immutable hota hai — ek baar banne ke baad change nahi hota.",
            hint = "Create a tuple coordinates = (10, 20) and print both values.",
            starterCode = "coordinates = (10, 20)\nprint(coordinates[0], coordinates[1])",
            solutionCode = "coordinates = (10, 20)\nprint(coordinates[0], coordinates[1])",
            walkthrough = listOf(
                CodeWalkthroughLine("coordinates = (10, 20)", "Creates an immutable tuple with 2 integers.", "2 पूर्णांकों का टपल बनाता है।", "2 numbers ka immutable tuple banata hai.")
            ),
            testCases = listOf(
                AssessmentTestCase(
                    label = "Accesses tuple elements by index",
                    expectedExactTrimmed = "10 20"
                )
            ),
            mcq = LessonMcq(
                questionEn = "What does immutable mean for a Python tuple?",
                questionHi = "Python टपल के लिए immutable का क्या अर्थ है?",
                questionHinglish = "Tuple ke immutable hone ka kya matlab hai?",
                options = listOf("It cannot be printed", "Its items cannot be modified after creation", "It can only hold strings", "It has no length"),
                correctIndex = 1,
                explanationEn = "Tuples cannot be mutated (no append, remove, or item reassignment)."
            ),
            vivaQuestions = listOf(
                VivaQa("How do you create a single-element tuple?", "Include a trailing comma, e.g. t = (5,).")
            )
        ),
        CurriculumLesson(
            id = "py_dictionaries_maps",
            track = CurriculumTrack.PYTHON,
            unitTitle = "Unit 3 · Collections",
            number = 13,
            title = "Dictionaries & Key-Value Maps",
            difficulty = "Beginner",
            xpReward = 35,
            fileName = "dict_demo.py",
            verificationKind = VerificationKind.PYTHON_EXECUTION,
            summaryEn = "A dictionary maps unique keys to values using curly braces {}. Looking up a value by key is fast and expressive for student records and JSON data.",
            summaryHi = "डिक्शनरी {} का उपयोग करके यूनिक कुंजियों (keys) को मानों (values) से जोड़ती है।",
            summaryHinglish = "Dictionary {} mein key-value pairs store karti hai — jaise student ka naam aur marks.",
            hint = "Store name and marks in student dict and print student['marks'].",
            starterCode = "student = {\"name\": \"Aarav\", \"marks\": 94}\nprint(student[\"name\"], student[\"marks\"])",
            solutionCode = "student = {\"name\": \"Aarav\", \"marks\": 94}\nprint(student[\"name\"], student[\"marks\"])",
            walkthrough = listOf(
                CodeWalkthroughLine("student[\"marks\"]", "Looks up the value associated with key 'marks'.", "'marks' कुंजी से जुड़ा मान निकालता है।", "'marks' key ki value fetch karta hai.")
            ),
            testCases = listOf(
                AssessmentTestCase(
                    label = "Prints student name and marks",
                    expectedExactTrimmed = "Aarav 94"
                )
            ),
            mcq = LessonMcq(
                questionEn = "Which method safely returns a default value if a key is missing from a dict?",
                questionHi = "डिक्शनरी में कुंजी न होने पर डिफ़ॉल्ट मान सुरक्षित रूप से कौन सा मेथड देता है?",
                questionHinglish = "Dictionary mein key missing hone par safe default value kaunsa method deta hai?",
                options = listOf("d.find()", "d.get(key, default)", "d.fetch()", "d.lookup()"),
                correctIndex = 1,
                explanationEn = "dict.get(key, default) avoids KeyError when a key does not exist."
            ),
            vivaQuestions = listOf(
                VivaQa("Can a Python dictionary have duplicate keys?", "No, assigning the same key again overwrites the previous value.")
            )
        ),
        CurriculumLesson(
            id = "py_exceptions_try_except",
            track = CurriculumTrack.PYTHON,
            unitTitle = "Unit 4 · Robust Programs",
            number = 14,
            title = "Handling Errors with try / except",
            difficulty = "Intermediate",
            xpReward = 40,
            fileName = "exceptions_demo.py",
            verificationKind = VerificationKind.PYTHON_EXECUTION,
            summaryEn = "Programs encounter invalid input or division by zero. Wrapping risky code in try/except lets your program handle errors gracefully without crashing.",
            summaryHi = "try/except का उपयोग करके आप रनटाइम त्रुटियों को संभाल सकते हैं ताकि प्रोग्राम क्रैश न हो।",
            summaryHinglish = "try/except block errors ko gracefully handle karta hai taaki program crash na ho.",
            hint = "Catch ZeroDivisionError and print Cannot divide by zero.",
            starterCode = "try:\n    print(10 / 0)\nexcept ZeroDivisionError:\n    print(\"Cannot divide by zero\")",
            solutionCode = "try:\n    print(10 / 0)\nexcept ZeroDivisionError:\n    print(\"Cannot divide by zero\")",
            walkthrough = listOf(
                CodeWalkthroughLine("except ZeroDivisionError:", "Runs only when division by zero happens in the try block.", "केवल शून्य से भाग देने की त्रुटि पर चलता है।", "Jab try block mein ZeroDivisionError aata hai tab chalta hai.")
            ),
            testCases = listOf(
                AssessmentTestCase(
                    label = "Handles ZeroDivisionError cleanly",
                    expectedExactTrimmed = "Cannot divide by zero"
                )
            ),
            mcq = LessonMcq(
                questionEn = "Which block always runs whether an exception occurred or not?",
                questionHi = "त्रुटि आए या न आए, कौन सा ब्लॉक हमेशा चलता है?",
                questionHinglish = "Error aaye ya na aaye, kaunsa block hamesha execute hota hai?",
                options = listOf("except", "else", "finally", "catch"),
                correctIndex = 2,
                explanationEn = "The finally block always executes for cleanup."
            ),
            vivaQuestions = listOf(
                VivaQa("Why should we avoid bare except: clauses?", "Catching specific exceptions avoids hiding unexpected bugs like KeyboardInterrupt or NameError.")
            )
        ),
        CurriculumLesson(
            id = "sql_group_by_aggregates",
            track = CurriculumTrack.SQL,
            unitTitle = "SQL · Aggregation & Grouping",
            number = 4,
            title = "GROUP BY, COUNT & AVG",
            difficulty = "Intermediate",
            xpReward = 40,
            fileName = "sql_group_by.sql",
            verificationKind = VerificationKind.SQL_EXECUTION,
            summaryEn = "Aggregate functions like COUNT(), SUM(), and AVG() summarize rows. Combined with GROUP BY, they compute per-category statistics for CBSE Class XII CS & IP.",
            summaryHi = "COUNT(), SUM() और AVG() जैसे एग्रीगेट फ़ंक्शन GROUP BY के साथ प्रत्येक श्रेणी का सारांश निकालते हैं।",
            summaryHinglish = "GROUP BY ke saath COUNT() aur AVG() har section ya category ke liye summary nikalte hain.",
            hint = "Group students by section and select section, COUNT(*) and AVG(marks).",
            starterCode = "SELECT section, COUNT(*) AS total, AVG(marks) AS avg_marks\nFROM students\nGROUP BY section\nORDER BY section;",
            solutionCode = "SELECT section, COUNT(*) AS total, AVG(marks) AS avg_marks\nFROM students\nGROUP BY section\nORDER BY section;",
            walkthrough = listOf(
                CodeWalkthroughLine("GROUP BY section", "Groups rows sharing the same section before aggregating.", "समान सेक्शन वाली पंक्तियों को एक समूह में रखता है।", "Same section wali rows ko group karta hai.")
            ),
            testCases = listOf(
                AssessmentTestCase(
                    label = "Computes per-section count and average",
                    sqlSeedStatements = listOf(
                        "CREATE TABLE students (id INTEGER PRIMARY KEY, name TEXT, section TEXT, marks INTEGER);",
                        "INSERT INTO students VALUES (1, 'Aarav', 'A', 90), (2, 'Diya', 'A', 80), (3, 'Kabir', 'B', 75);"
                    ),
                    expectedOutputContains = listOf("A", "2", "85")
                )
            ),
            mcq = LessonMcq(
                questionEn = "Which clause filters grouped rows AFTER GROUP BY?",
                questionHi = "GROUP BY के बाद समूहीकृत पंक्तियों को कौन सा क्लॉज़ फ़िल्टर करता है?",
                questionHinglish = "GROUP BY ke baad groups ko filter karne ke liye kaunsa clause use hota hai?",
                options = listOf("WHERE", "HAVING", "ORDER BY", "DISTINCT"),
                correctIndex = 1,
                explanationEn = "WHERE filters individual rows before grouping; HAVING filters groups after aggregation."
            ),
            vivaQuestions = listOf(
                VivaQa("Difference between COUNT(*) and COUNT(column)?", "COUNT(*) counts all rows including NULLs; COUNT(column) skips NULL values in that column.")
            )
        ),
        CurriculumLesson(
            id = "py_what_is_programming",
            track = CurriculumTrack.PYTHON,
            unitTitle = "Unit 1 · Absolute Beginner",
            number = 0,
            title = "What is Programming & Python?",
            difficulty = "Beginner",
            xpReward = 15,
            fileName = "what_is_programming.py",
            verificationKind = VerificationKind.PYTHON_EXECUTION,
            summaryEn = "Programming is giving clear step-by-step instructions to a computer. Python is a readable, beginner-friendly language used in schools, web apps, data science, and AI.",
            summaryHi = "प्रोग्रामिंग कंप्यूटर को स्पष्ट चरण-दर-चरण निर्देश देने की कला है। Python एक सरल और लोकप्रिय भाषा है।",
            summaryHinglish = "Programming ka matlab hai computer ko step-by-step instructions dena. Python ek simple aur powerful language hai.",
            hint = "Run print(\"Hello, Programmer!\") to execute your first instruction.",
            starterCode = "print(\"Hello, Programmer!\")",
            solutionCode = "print(\"Hello, Programmer!\")",
            walkthrough = listOf(
                CodeWalkthroughLine("print(\"Hello, Programmer!\")", "Tells Python to show this exact greeting on screen.", "Python को स्क्रीन पर यह संदेश दिखाने का निर्देश देता है।", "Python ko screen par ye message dikhane ke liye kehta hai.")
            ),
            testCases = listOf(
                AssessmentTestCase(
                    label = "Displays first greeting",
                    expectedExactTrimmed = "Hello, Programmer!"
                )
            ),
            mcq = LessonMcq(
                questionEn = "What is a computer program?",
                questionHi = "कंप्यूटर प्रोग्राम क्या होता है?",
                questionHinglish = "Computer program kya hota hai?",
                options = listOf("A hardware cable", "A step-by-step set of instructions for a computer", "Only a math formula", "A type of battery"),
                correctIndex = 1,
                explanationEn = "A program is an ordered sequence of instructions executed by a computer."
            ),
            vivaQuestions = listOf(
                VivaQa("Why is Python popular for beginners?", "Its syntax reads almost like plain English and avoids unnecessary punctuation.")
            )
        ),
        CurriculumLesson(
            id = "py_variables_naming",
            track = CurriculumTrack.PYTHON,
            unitTitle = "Unit 2 · Variables & Types",
            number = 15,
            title = "Variables & Naming Rules",
            difficulty = "Beginner",
            xpReward = 25,
            fileName = "variables_naming.py",
            verificationKind = VerificationKind.PYTHON_EXECUTION,
            summaryEn = "A variable is a named label for storing a value. Variable names can contain letters, digits, and underscores, must not start with a digit, and are case-sensitive.",
            summaryHi = "वेरिएबल किसी मान को रखने का नामित लेबल है। नाम अक्षरों, अंकों और अंडरस्कोर से बन सकता है लेकिन अंक से शुरू नहीं हो सकता।",
            summaryHinglish = "Variable ek named label hai jisme value store hoti hai. Naam letter ya _ se start hona chahiye, digit se nahi.",
            hint = "Assign student_age = 16 and print(student_age).",
            starterCode = "student_age = 16\nprint(student_age)",
            solutionCode = "student_age = 16\nprint(student_age)",
            walkthrough = listOf(CodeWalkthroughLine("student_age = 16", "Stores 16 under the snake_case label student_age.", "16 को student_age नाम में रखता है।", "student_age mein 16 store karta hai.")),
            testCases = listOf(AssessmentTestCase(label = "Prints 16", expectedExactTrimmed = "16")),
            mcq = LessonMcq("Which variable name is VALID in Python?", "Python में कौन सा वेरिएबल नाम सही है?", "Python mein kaunsa variable name valid hai?", listOf("2score", "student_score", "student-score", "class"), 1, "snake_case with letters and underscores is valid; digits cannot start a name."),
            vivaQuestions = listOf(VivaQa("Is Age different from age in Python?", "Yes, Python identifiers are case-sensitive."))
        ),
        CurriculumLesson(
            id = "py_user_input",
            track = CurriculumTrack.PYTHON,
            unitTitle = "Unit 2 · Variables & Types",
            number = 16,
            title = "Taking User Input with input()",
            difficulty = "Beginner",
            xpReward = 25,
            fileName = "user_input.py",
            verificationKind = VerificationKind.PYTHON_EXECUTION,
            summaryEn = "input() pauses the program, displays a prompt, and returns whatever the user types as a string (str).",
            summaryHi = "input() प्रोग्राम को रोककर उपयोगकर्ता से टेक्स्ट लेता है और उसे स्ट्रिंग के रूप में लौटाता है।",
            summaryHinglish = "input() user se keyboard par input leta hai aur hamesha string (str) return karta hai.",
            hint = "Read city = input() and print(\"City:\", city).",
            starterCode = "city = input(\"Enter city: \")\nprint(\"City:\", city)",
            solutionCode = "city = input(\"Enter city: \")\nprint(\"City:\", city)",
            walkthrough = listOf(CodeWalkthroughLine("city = input(\"Enter city: \")", "Waits for user input and stores it in city.", "उपयोगकर्ता के इनपुट का इंतज़ार करता है।", "User ke type karne ka wait karta hai.")),
            testCases = listOf(AssessmentTestCase(label = "Reads and prints city", stdinLines = listOf("Delhi"), expectedOutputContains = listOf("City: Delhi"))),
            mcq = LessonMcq("What data type does input() always return?", "input() हमेशा किस डेटा टाइप में मान देता है?", "input() hamesha kis data type mein value deta hai?", listOf("int", "float", "str", "bool"), 2, "input() always returns a string (str)."),
            vivaQuestions = listOf(VivaQa("How do you convert input() to an integer?", "Wrap it in int(input(...))."))
        ),
        CurriculumLesson(
            id = "py_numbers_arithmetic",
            track = CurriculumTrack.PYTHON,
            unitTitle = "Unit 2 · Variables & Types",
            number = 17,
            title = "Numbers & Arithmetic Operators",
            difficulty = "Beginner",
            xpReward = 25,
            fileName = "arithmetic_ops.py",
            verificationKind = VerificationKind.PYTHON_EXECUTION,
            summaryEn = "Python supports +, -, *, / (float division), // (floor division), % (remainder/modulo), and ** (exponentiation).",
            summaryHi = "Python में +, -, *, /, // (पूर्ण भाग), % (शेषफल), और ** (घात) ऑपरेटर होते हैं।",
            summaryHinglish = "Python mein / decimal division deta hai, // integer quotient deta hai, % remainder aur ** power nikalta hai.",
            hint = "Print 17 // 5 and 17 % 5.",
            starterCode = "print(17 // 5, 17 % 5)",
            solutionCode = "print(17 // 5, 17 % 5)",
            walkthrough = listOf(CodeWalkthroughLine("17 // 5", "Floor division gives quotient 3.", "पूर्ण भाग 3 देता है।", "Floor division quotient 3 deta hai.")),
            testCases = listOf(AssessmentTestCase(label = "Computes 3 and 2", expectedExactTrimmed = "3 2")),
            mcq = LessonMcq("What is the result of 2 ** 4 in Python?", "Python में 2 ** 4 का मान क्या है?", "Python mein 2 ** 4 ka output kya hoga?", listOf("6", "8", "16", "24"), 2, "** is exponentiation: 2^4 = 16."),
            vivaQuestions = listOf(VivaQa("Difference between / and //?", "/ always returns float; // performs floor division."))
        ),
        CurriculumLesson(
            id = "py_type_conversion",
            track = CurriculumTrack.PYTHON,
            unitTitle = "Unit 2 · Variables & Types",
            number = 18,
            title = "Type Conversion (int, float, str)",
            difficulty = "Beginner",
            xpReward = 25,
            fileName = "type_conversion.py",
            verificationKind = VerificationKind.PYTHON_EXECUTION,
            summaryEn = "Use int(), float(), and str() to convert values between numbers and text safely before performing arithmetic or string concatenation.",
            summaryHi = "int(), float() और str() से मानों को एक टाइप से दूसरे टाइप में बदला जाता है।",
            summaryHinglish = "int(), float() aur str() se text aur numbers ke beech type convert karte hain.",
            hint = "Convert \"25\" to int and add 5.",
            starterCode = "n = int(\"25\")\nprint(n + 5)",
            solutionCode = "n = int(\"25\")\nprint(n + 5)",
            walkthrough = listOf(CodeWalkthroughLine("int(\"25\")", "Converts string \"25\" into integer 25.", "स्ट्रिंग \"25\" को संख्या 25 में बदलता है।", "String \"25\" ko integer 25 banata hai.")),
            testCases = listOf(AssessmentTestCase(label = "Prints 30", expectedExactTrimmed = "30")),
            mcq = LessonMcq("What happens if you run int(\"abc\")?", "int(\"abc\") चलाने पर क्या होता है?", "int(\"abc\") run karne par kya hota hai?", listOf("Returns 0", "Raises ValueError", "Returns \"abc\"", "Returns None"), 1, "Non-numeric text cannot be parsed as an integer and raises ValueError."),
            vivaQuestions = listOf(VivaQa("Why convert input() before adding numbers?", "Because input() returns str, and adding two strings concatenates them instead of doing math."))
        ),
        CurriculumLesson(
            id = "py_comparisons_logic",
            track = CurriculumTrack.PYTHON,
            unitTitle = "Unit 2 · Control Flow",
            number = 19,
            title = "Comparison & Boolean Logic",
            difficulty = "Beginner",
            xpReward = 30,
            fileName = "boolean_logic.py",
            verificationKind = VerificationKind.PYTHON_EXECUTION,
            summaryEn = "Comparisons (==, !=, <, >, <=, >=) evaluate to True or False. Combine conditions with and, or, and not.",
            summaryHi = "तुलना ऑपरेटर True या False देते हैं। इन्हें and, or, not से जोड़ा जा सकता है।",
            summaryHinglish = "Comparison operators True ya False dete hain, aur and/or/not se conditions combine hoti hain.",
            hint = "Check if marks >= 33 and attendance >= 75.",
            starterCode = "marks = 72\nattendance = 85\nprint(marks >= 33 and attendance >= 75)",
            solutionCode = "marks = 72\nattendance = 85\nprint(marks >= 33 and attendance >= 75)",
            walkthrough = listOf(CodeWalkthroughLine("marks >= 33 and attendance >= 75", "True only when both conditions are True.", "दोनों शर्तें सही होने पर True।", "Dono conditions true hon tabhi True.")),
            testCases = listOf(AssessmentTestCase(label = "Evaluates to True", expectedExactTrimmed = "True")),
            mcq = LessonMcq("Which operator checks equality in Python?", "Python में समानता जांचने के लिए कौन सा ऑपरेटर है?", "Python mein equality check karne ke liye kaunsa operator use hota hai?", listOf("=", "==", "===", "!="), 1, "= assigns a value; == compares two values."),
            vivaQuestions = listOf(VivaQa("What does not True evaluate to?", "False."))
        ),
        CurriculumLesson(
            id = "py_break_continue",
            track = CurriculumTrack.PYTHON,
            unitTitle = "Unit 2 · Control Flow",
            number = 20,
            title = "Loop Control: break & continue",
            difficulty = "Beginner",
            xpReward = 30,
            fileName = "break_continue.py",
            verificationKind = VerificationKind.PYTHON_EXECUTION,
            summaryEn = "break exits a loop immediately, while continue skips the rest of the current iteration and moves to the next one.",
            summaryHi = "break लूप को तुरंत समाप्त करता है, जबकि continue वर्तमान चक्र छोड़कर अगले पर जाता है।",
            summaryHinglish = "break loop ko turant rok deta hai aur continue current step skip karke next iteration par jata hai.",
            hint = "Skip 2 using continue and stop at 4 using break.",
            starterCode = "for i in range(1, 6):\n    if i == 2:\n        continue\n    if i == 4:\n        break\n    print(i)",
            solutionCode = "for i in range(1, 6):\n    if i == 2:\n        continue\n    if i == 4:\n        break\n    print(i)",
            walkthrough = listOf(CodeWalkthroughLine("if i == 2: continue", "Skips printing 2.", "2 को प्रिंट किए बिना आगे बढ़ता है।", "2 ko skip karke aage badhta hai.")),
            testCases = listOf(AssessmentTestCase(label = "Prints 1 and 3", expectedExactTrimmed = "1\n3")),
            mcq = LessonMcq("Which statement terminates the loop completely?", "कौन सा कथन लूप को पूरी तरह समाप्त करता है?", "Kaunsa statement loop ko poori tarah khatam karta hai?", listOf("continue", "pass", "break", "skip"), 2, "break exits the enclosing loop immediately."),
            vivaQuestions = listOf(VivaQa("What does pass do in Python?", "pass is a no-op placeholder statement."))
        ),
        CurriculumLesson(
            id = "py_string_methods",
            track = CurriculumTrack.PYTHON,
            unitTitle = "Unit 3 · Strings & Collections",
            number = 21,
            title = "String Methods (strip, upper, split)",
            difficulty = "Beginner",
            xpReward = 30,
            fileName = "string_methods.py",
            verificationKind = VerificationKind.PYTHON_EXECUTION,
            summaryEn = "Strings have built-in methods like .strip(), .upper(), .lower(), .replace(), and .split() that return new strings or lists without modifying the original.",
            summaryHi = "स्ट्रिंग के .strip(), .upper(), .lower(), .replace() और .split() मेथड टेक्स्ट को प्रोसेस करते हैं।",
            summaryHinglish = "String methods jaise .strip(), .upper(), .split() text ko clean aur format karne ke kaam aate hain.",
            hint = "Strip whitespace and convert \"  pystudio  \" to uppercase.",
            starterCode = "text = \"  pystudio  \"\nprint(text.strip().upper())",
            solutionCode = "text = \"  pystudio  \"\nprint(text.strip().upper())",
            walkthrough = listOf(CodeWalkthroughLine("text.strip().upper()", "Removes spaces at both ends then uppercases.", "किनारों के स्पेस हटाकर बड़े अक्षर बनाता है।", "Extra spaces hata kar uppercase karta hai.")),
            testCases = listOf(AssessmentTestCase(label = "Prints PYSTUDIO", expectedExactTrimmed = "PYSTUDIO")),
            mcq = LessonMcq("What does \"a,b,c\".split(\",\") return?", "\"a,b,c\".split(\",\") क्या लौटाता है?", "\"a,b,c\".split(\",\") kya return karta hai?", listOf("A tuple", "A list ['a', 'b', 'c']", "A dict", "An integer 3"), 1, "split() breaks a string into a list of substrings."),
            vivaQuestions = listOf(VivaQa("Are Python strings mutable?", "No, strings are immutable; methods return new strings."))
        ),
        CurriculumLesson(
            id = "py_sets_operations",
            track = CurriculumTrack.PYTHON,
            unitTitle = "Unit 3 · Strings & Collections",
            number = 22,
            title = "Sets & Unique Elements",
            difficulty = "Intermediate",
            xpReward = 35,
            fileName = "sets_demo.py",
            verificationKind = VerificationKind.PYTHON_EXECUTION,
            summaryEn = "A set stores unordered unique elements. Duplicate items are automatically removed, and sets support union (|) and intersection (&).",
            summaryHi = "सेट अद्वितीय (unique) मानों का समूह है जो डुप्लिकेट अपने आप हटा देता है।",
            summaryHinglish = "Set unique elements store karta hai — duplicates automatically remove ho jaate hain.",
            hint = "Convert [1, 2, 2, 3, 3] to a set and print len(s).",
            starterCode = "nums = [1, 2, 2, 3, 3]\nunique_nums = set(nums)\nprint(len(unique_nums))",
            solutionCode = "nums = [1, 2, 2, 3, 3]\nunique_nums = set(nums)\nprint(len(unique_nums))",
            walkthrough = listOf(CodeWalkthroughLine("set(nums)", "Deduplicates the list into {1, 2, 3}.", "डुप्लिकेट हटाकर {1, 2, 3} बनाता है।", "Duplicates hata kar unique set banata hai.")),
            testCases = listOf(AssessmentTestCase(label = "Prints 3 unique items", expectedExactTrimmed = "3")),
            mcq = LessonMcq("How do you create an empty set in Python?", "Python में खाली सेट कैसे बनाते हैं?", "Python mein empty set kaise banate hain?", listOf("{}", "set()", "[]", "()"), 1, "{} creates an empty dict; set() creates an empty set."),
            vivaQuestions = listOf(VivaQa("Can a set be indexed with s[0]?", "No, sets are unordered and do not support indexing."))
        ),
        CurriculumLesson(
            id = "py_functions_return",
            track = CurriculumTrack.PYTHON,
            unitTitle = "Unit 4 · Functions & Modularity",
            number = 23,
            title = "Functions, Parameters & return",
            difficulty = "Intermediate",
            xpReward = 35,
            fileName = "functions_return.py",
            verificationKind = VerificationKind.PYTHON_EXECUTION,
            summaryEn = "Functions group reusable logic with def. Parameters accept inputs and return sends a computed value back to the caller.",
            summaryHi = "def से बने फ़ंक्शन पैरामीटर लेते हैं और return से परिणाम वापस भेजते हैं।",
            summaryHinglish = "def se reusable function banta hai jo parameters leta hai aur return se value wapas deta hai.",
            hint = "Define add(a, b) returning a + b and print add(7, 8).",
            starterCode = "def add(a, b):\n    return a + b\n\nprint(add(7, 8))",
            solutionCode = "def add(a, b):\n    return a + b\n\nprint(add(7, 8))",
            walkthrough = listOf(CodeWalkthroughLine("return a + b", "Exits the function and sends back the sum.", "योगफल वापस लौटाता है।", "Sum wapas caller ko bhejta hai.")),
            testCases = listOf(AssessmentTestCase(label = "Returns 15", expectedExactTrimmed = "15")),
            mcq = LessonMcq("What does a function return if there is no return statement?", "यदि return न लिखा हो तो फ़ंक्शन क्या लौटाता है?", "Agar function mein return na ho to kya milta hai?", listOf("0", "False", "None", "Error"), 2, "Python functions implicitly return None."),
            vivaQuestions = listOf(VivaQa("Difference between parameter and argument?", "A parameter is the variable in def; an argument is the actual value passed when calling."))
        ),
        CurriculumLesson(
            id = "py_list_slicing",
            track = CurriculumTrack.PYTHON,
            unitTitle = "Unit 3 · Strings & Collections",
            number = 24,
            title = "Indexing & List Slicing",
            difficulty = "Intermediate",
            xpReward = 35,
            fileName = "list_slicing.py",
            verificationKind = VerificationKind.PYTHON_EXECUTION,
            summaryEn = "Slicing uses [start:stop:step] to extract a sublist. start is inclusive and stop is exclusive. Negative indices count from the end.",
            summaryHi = "स्लाइसिंग [start:stop:step] से लिस्ट का हिस्सा निकाला जाता है।",
            summaryHinglish = "Slicing [start:stop] se list ka ek hissa nikalte hain — start included hota hai, stop excluded.",
            hint = "Slice items[1:4] from [10, 20, 30, 40, 50].",
            starterCode = "items = [10, 20, 30, 40, 50]\nprint(items[1:4])",
            solutionCode = "items = [10, 20, 30, 40, 50]\nprint(items[1:4])",
            walkthrough = listOf(CodeWalkthroughLine("items[1:4]", "Selects indices 1, 2, 3 -> [20, 30, 40].", "इंडेक्स 1 से 3 तक चुनता है।", "Index 1, 2, 3 ke elements nikalta hai.")),
            testCases = listOf(AssessmentTestCase(label = "Slices [20, 30, 40]", expectedExactTrimmed = "[20, 30, 40]")),
            mcq = LessonMcq("What does nums[-1] access?", "nums[-1] किस तत्व को चुनता है?", "nums[-1] kis element ko access karta hai?", listOf("First element", "Last element", "Second element", "Error"), 1, "Negative index -1 refers to the last element."),
            vivaQuestions = listOf(VivaQa("How do you reverse a list using slicing?", "nums[::-1]."))
        )
    )

    val lessons: List<CurriculumLesson> = coreLessons + CurriculumCatalogBatch2.lessons + CurriculumCatalogBatch3.lessons + CurriculumCatalogBatch4.lessons

    fun lessonsFor(track: CurriculumTrack): List<CurriculumLesson> =
        lessons.filter { it.track == track }

    fun findById(id: String): CurriculumLesson? =
        lessons.firstOrNull { it.id == id }

    /**
     * Validates schema integrity of the entire curriculum catalog for automated testing.
     * Returns an empty list if every lesson has unique IDs, non-empty multilingual summaries,
     * valid MCQ indices, and at least one verification test case.
     */
    fun validateCurriculumSchema(): List<String> {
        val errors = mutableListOf<String>()
        val seenIds = mutableSetOf<String>()
        for (lesson in lessons) {
            if (!seenIds.add(lesson.id)) errors += "Duplicate lesson id: ${lesson.id}"
            if (lesson.title.isBlank()) errors += "Blank title in ${lesson.id}"
            if (lesson.summaryEn.isBlank() || lesson.summaryHi.isBlank() || lesson.summaryHinglish.isBlank()) {
                errors += "Missing multilingual summary in ${lesson.id}"
            }
            if (lesson.starterCode.isBlank() || lesson.solutionCode.isBlank()) {
                errors += "Blank code in ${lesson.id}"
            }
            if (lesson.testCases.isEmpty()) errors += "No test cases in ${lesson.id}"
            if (lesson.mcq.correctIndex !in lesson.mcq.options.indices) {
                errors += "Invalid MCQ answer index in ${lesson.id}"
            }
        }
        return errors
    }
}
