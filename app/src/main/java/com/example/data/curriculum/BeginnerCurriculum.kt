package com.example.data.curriculum

import com.example.model.Course
import com.example.model.CourseLevel
import com.example.model.CourseUnit
import com.example.model.ExerciseQuestion
import com.example.model.ExerciseType
import com.example.model.Lesson
import com.example.model.LessonNodeType
import com.example.model.LocalizedText

object BeginnerCurriculum {

    val courses: List<Course> = listOf(
        pythonCourse(),
        javascriptCourse(),
        htmlCourse(),
        cssCourse(),
        cCourse(),
        cppCourse(),
        javaCourse(),
        phpCourse(),
        sqlCourse()
    )

    private fun pythonCourse() = Course(
        id = "python_beg",
        title = LocalizedText("Python", "পাইথন (Python)", "पायथन (Python)"),
        subtitle = LocalizedText(
            "Variables, loops, functions & problem solving from scratch",
            "শুরু থেকে ভ্যারিয়েবল, লুপ, ফাংশন ও প্রবলেম সলভিং",
            "शुरुआत से वेरिएबल्स, लूप्स, फ़ंक्शंस और कोडिंग"
        ),
        level = CourseLevel.BEGINNER,
        languageKey = "python",
        accentColorHex = 0xFF10B981,
        units = listOf(
            CourseUnit(
                id = "py_u1",
                title = LocalizedText("Unit 1: First Steps in Python", "ইউনিট ১: পাইথনের প্রথম ধাপ", "यूनिट 1: पायथन की शुरुआत"),
                description = LocalizedText("Output, variables, and data types", "আউটপুট, ভ্যারিয়েবল ও ডেটা টাইপ", "आउटपुट, वेरिएबल और डेटा टाइप"),
                lessons = listOf(
                    Lesson(
                        id = "py_l1",
                        courseId = "python_beg",
                        unitId = "py_u1",
                        orderIndex = 0,
                        nodeType = LessonNodeType.STANDARD,
                        title = LocalizedText("Print & Variables", "প্রিন্ট ও ভ্যারিয়েবল", "प्रिंट और वेरिएबल्स"),
                        intro = LocalizedText(
                            "Every Python journey begins with print() and storing values in variables.",
                            "পাইথনের যাত্রা শুরু হয় print() ফাংশন এবং ভ্যারিয়েবলে ডেটা সংরক্ষণের মাধ্যমে।",
                            "पायथन की शुरुआत print() और वेरिएबल में मान सहेजने से होती है।"
                        ),
                        explanation = LocalizedText(
                            "Use print() to display text or numbers. Variables hold data using '=' without needing type keywords.",
                            "স্ক্রিনে কিছু দেখাতে print() ব্যবহার করুন। পাইথনে '=' দিয়ে সরাসরি ভ্যারিয়েবলে মান রাখা যায়।",
                            "स्क्रीन पर दिखाने के लिए print() का उपयोग करें। '=' से सीधे वेरिएबल बनाए जाते हैं।"
                        ),
                        stepByStep = listOf(
                            LocalizedText("1. Create a string variable: name = \"CodeLingo\"", "১. একটি স্ট্রিং ভ্যারিয়েবল তৈরি করুন: name = \"CodeLingo\"", "1. एक स्ट्रिंग वेरिएबल बनाएँ: name = \"CodeLingo\""),
                            LocalizedText("2. Create an integer variable: level = 1", "২. একটি সংখ্যা ভ্যারিয়েবল: level = 1", "2. एक संख्या वेरिएबल: level = 1"),
                            LocalizedText("3. Pass both to print(name, level)", "৩. print(name, level) দিয়ে আউটপুট দেখান", "3. print(name, level) से आउटपुट दिखाएँ")
                        ),
                        codeExample = """
                            name = "CodeLingo"
                            level = 1
                            print("App:", name, "Level:", level)
                        """.trimIndent(),
                        expectedOutput = "App: CodeLingo Level: 1",
                        xpReward = 10,
                        gemsReward = 5,
                        questions = listOf(
                            ExerciseQuestion(
                                id = "py_l1_q1",
                                type = ExerciseType.MULTIPLE_CHOICE,
                                prompt = LocalizedText(
                                    "Which Python function outputs text to the console?",
                                    "কোন ফাংশন কনসোলে টেক্সট আউটপুট দেয়?",
                                    "कौन-सा फ़ंक्शन कंसोल में टेक्स्ट प्रिंट करता है?"
                                ),
                                options = listOf("print()", "echo()", "console.log()", "printf()"),
                                correctAnswer = "print()",
                                hint = LocalizedText("It starts with the letter 'p' and takes parentheses.", "'p' দিয়ে শুরু হয়।", "यह 'p' से शुरू होता है।"),
                                explanation = LocalizedText("Python uses built-in print() to display output.", "পাইথনে আউটপুটের জন্য print() ব্যবহৃত হয়।", "पायथन में print() आउटपुट दिखाता है।")
                            ),
                            ExerciseQuestion(
                                id = "py_l1_q2",
                                type = ExerciseType.FILL_BLANK,
                                prompt = LocalizedText(
                                    "Fill in the blank to assign 50 to variable xp:",
                                    "xp ভ্যারিয়েবলে 50 রাখতে শূন্যস্থান পূরণ করুন:",
                                    "xp वेरिएबल में 50 असाइन करने के लिए रिक्त स्थान भरें:"
                                ),
                                codeSnippet = "xp ___ 50\nprint(xp)",
                                options = listOf("=", "==", "->", ":="),
                                correctAnswer = "=",
                                explanation = LocalizedText("Single '=' assigns a value; '==' compares values.", "একক '=' মান নির্ধারণ করে।", "एकल '=' मान असाइन करता है।")
                            ),
                            ExerciseQuestion(
                                id = "py_l1_q3",
                                type = ExerciseType.TRUE_FALSE,
                                prompt = LocalizedText(
                                    "True or False: In Python, you must write 'int' before declaring an integer variable.",
                                    "সত্য না মিথ্যা: পাইথনে পূর্ণসংখ্যা ভ্যারিয়েবলের আগে 'int' লিখতে হয়।",
                                    "सत्य या असत्य: पायथन में वेरिएबल से पहले 'int' लिखना अनिवार्य है।"
                                ),
                                options = listOf("True", "False"),
                                correctAnswer = "False",
                                explanation = LocalizedText("Python is dynamically typed—just write x = 10.", "পাইথন ডাইনামিক টাইপড, তাই 'int' লিখতে হয় না।", "पायथन डायनामिकली टाइप्ड है, सीधे x = 10 लिखें।")
                            ),
                            ExerciseQuestion(
                                id = "py_l1_q4",
                                type = ExerciseType.PREDICT_OUTPUT,
                                prompt = LocalizedText(
                                    "What will this Python snippet print?",
                                    "এই পাইথন কোডটির আউটপুট কী হবে?",
                                    "इस पायथन कोड का आउटपुट क्या होगा?"
                                ),
                                codeSnippet = "a = 4\nb = 3\nprint(a * b)",
                                options = listOf("12", "7", "43", "Error"),
                                correctAnswer = "12",
                                explanation = LocalizedText("4 * 3 evaluates to 12.", "4 * 3 এর মান 12।", "4 * 3 का परिणाम 12 है।")
                            )
                        )
                    ),
                    Lesson(
                        id = "py_l2",
                        courseId = "python_beg",
                        unitId = "py_u1",
                        orderIndex = 1,
                        nodeType = LessonNodeType.STANDARD,
                        title = LocalizedText("Conditions & Loops", "শর্ত ও লুপ", "कंडीशंस और लूप्स"),
                        intro = LocalizedText(
                            "Control program flow with if/else branches and for loops.",
                            "if/else এবং for লুপ দিয়ে প্রোগ্রামের প্রবাহ নিয়ন্ত্রণ করুন।",
                            "if/else और for लूप से प्रोग्राम का प्रवाह नियंत्रित करें।"
                        ),
                        explanation = LocalizedText(
                            "Python uses indentation (4 spaces) to define blocks inside if statements and loops, ending the header line with ':'.",
                            "পাইথনে ব্লক বোঝাতে ইন্ডেন্টেশন এবং ':' চিহ্ন ব্যবহৃত হয়।",
                            "पायथन में ब्लॉक बनाने के लिए इंडेंटेशन और ':' का उपयोग होता है।"
                        ),
                        stepByStep = listOf(
                            LocalizedText("1. Write if score >= 80:", "১. লিখুন if score >= 80:", "1. लिखें if score >= 80:"),
                            LocalizedText("2. Indent the body inside the if block", "২. পরের লাইনে ৪ স্পেস ইন্ডেন্ট দিন", "2. अंदर की लाइन को इंडेंट करें"),
                            LocalizedText("3. Use for i in range(3): to repeat 3 times", "৩. ৩ বার চালাতে for i in range(3): লিখুন", "3. 3 बार दोहराने के लिए for i in range(3): लिखें")
                        ),
                        codeExample = """
                            for i in range(1, 4):
                                if i == 2:
                                    print("Two!")
                                else:
                                    print(i)
                        """.trimIndent(),
                        expectedOutput = "1\nTwo!\n3",
                        xpReward = 15,
                        gemsReward = 6,
                        questions = listOf(
                            ExerciseQuestion(
                                id = "py_l2_q1",
                                type = ExerciseType.FIND_ERROR,
                                prompt = LocalizedText(
                                    "Find the syntax bug in this if statement:",
                                    "এই if স্টেটমেন্টের সিনট্যাক্স ভুলটি খুঁজে বের করুন:",
                                    "इस if स्टेटमेंट में सिंटैक्स त्रुटि पहचानें:"
                                ),
                                codeSnippet = "if score > 10\n    print(\"Win\")",
                                options = listOf("Missing ':' after 10", "Missing semicolon ';'", "Quotes should be single", "print must be uppercase"),
                                correctAnswer = "Missing ':' after 10",
                                explanation = LocalizedText("Every Python if/for/def header must end with a colon ':'.", "প্রতিটি if লাইনের শেষে ':' থাকতে হবে।", "हर if लाइन के अंत में ':' होना ज़रूरी है।")
                            ),
                            ExerciseQuestion(
                                id = "py_l2_q2",
                                type = ExerciseType.ARRANGE_BLOCKS,
                                prompt = LocalizedText(
                                    "Arrange the blocks in order to print 0, 1, 2:",
                                    "0, 1, 2 প্রিন্ট করতে কোড ব্লকগুলো সাজান:",
                                    "0, 1, 2 प्रिंट करने के लिए कोड ब्लॉक्स सही क्रम में लगाएँ:"
                                ),
                                options = listOf("    print(i)", "for i in range(3):", "print(\"Done\")"),
                                correctAnswer = "for i in range(3):|    print(i)|print(\"Done\")",
                                explanation = LocalizedText("Start with the loop header, indented print inside, then Done outside.", "প্রথমে লুপ, তারপর ইন্ডেন্টেড print(i), শেষে Done।", "पहले लूप, फिर इंडेंटेड print(i), अंत में Done।")
                            ),
                            ExerciseQuestion(
                                id = "py_l2_q3",
                                type = ExerciseType.WRITE_MISSING_CODE,
                                prompt = LocalizedText(
                                    "Type the missing keyword to loop over items:",
                                    "লিস্টের প্রতিটি আইটেমে ঘুরতে সঠিক কীওয়ার্ড লিখুন:",
                                    "लूप पूरा करने के लिए सही कीवर्ड टाइप करें:"
                                ),
                                codeSnippet = "___ x in [10, 20]:\n    print(x)",
                                correctAnswer = "for",
                                acceptablePatterns = listOf("for"),
                                hint = LocalizedText("3-letter loop keyword", "৩ অক্ষরের লুপ কীওয়ার্ড", "3 अक्षरों का लूप कीवर्ड"),
                                explanation = LocalizedText("'for x in list:' iterates over every item.", "'for x in list:' দিয়ে প্রতিটি উপাদান পড়া হয়।", "'for x in list:' हर आइटम पर लूप चलाता है।")
                            )
                        )
                    ),
                    Lesson(
                        id = "py_l3",
                        courseId = "python_beg",
                        unitId = "py_u1",
                        orderIndex = 2,
                        nodeType = LessonNodeType.BOSS,
                        title = LocalizedText("Boss: Functions & Debugging", "বস চ্যালেঞ্জ: ফাংশন ও ডিবাগিং", "बॉस चैलेंज: फ़ंक्शंस और डीबगिंग"),
                        intro = LocalizedText(
                            "Prove your Python foundation by matching concepts, writing code, and fixing a bug!",
                            "কনসেপ্ট ম্যাচিং, কোড লেখা ও বাগ ফিক্স করে বস চ্যালেঞ্জ জিতুন!",
                            "कॉन्सेप्ट मैचिंग, कोड लेखन और डीबगिंग से बॉस चैलेंज जीतें!"
                        ),
                        explanation = LocalizedText(
                            "Define reusable functions with def name(param): and return results using return.",
                            "def কীওয়ার্ড দিয়ে ফাংশন তৈরি করে return দিয়ে মান ফেরত দেওয়া হয়।",
                            "def से फ़ंक्शन बनाएँ और return से मान वापस भेजें।"
                        ),
                        stepByStep = listOf(
                            LocalizedText("1. Use def add(a, b):", "১. def add(a, b): লিখুন", "1. def add(a, b): लिखें"),
                            LocalizedText("2. Return a + b", "২. return a + b ফেরত দিন", "2. return a + b वापस करें")
                        ),
                        codeExample = """
                            def double(n):
                                return n * 2

                            print(double(7))
                        """.trimIndent(),
                        expectedOutput = "14",
                        xpReward = 25,
                        gemsReward = 12,
                        questions = listOf(
                            ExerciseQuestion(
                                id = "py_l3_q1",
                                type = ExerciseType.MATCH_CONCEPTS,
                                prompt = LocalizedText(
                                    "Match each Python keyword to its purpose:",
                                    "প্রতিটি পাইথন কীওয়ার্ড তার কাজের সাথে মেলাও:",
                                    "प्रत्येक पायथन कीवर्ड को उसके कार्य से मिलाएँ:"
                                ),
                                matchPairs = listOf(
                                    "def" to "Define a function",
                                    "return" to "Send back a result",
                                    "elif" to "Else-if branch",
                                    "len()" to "Get collection size"
                                ),
                                correctAnswer = "ok",
                                explanation = LocalizedText("Functions use def/return, branches use if/elif/else.", "ফাংশনে def/return এবং শর্তে elif ব্যবহৃত হয়।", "फ़ंक्शन में def/return और शर्त में elif उपयोग होता है।")
                            ),
                            ExerciseQuestion(
                                id = "py_l3_q2",
                                type = ExerciseType.DEBUG_PROGRAM,
                                prompt = LocalizedText(
                                    "Debug this function so square(4) returns 16 instead of printing None:",
                                    "ফাংশনটি ঠিক করুন যাতে square(4) ১৬ রিটার্ন করে:",
                                    "इस फ़ंक्शन को डीबग करें ताकि square(4) 16 रिटर्न करे:"
                                ),
                                codeSnippet = "def square(n):\n    n * n\nprint(square(4))",
                                correctAnswer = "return n * n",
                                acceptablePatterns = listOf("return n * n", "return n*n", "return n ** 2", "return n**2"),
                                hint = LocalizedText("A function needs 'return' to output a value back to the caller.", "মান ফেরত দিতে return লিখুন।", "मान वापस करने के लिए return जोड़ें।"),
                                explanation = LocalizedText("Without 'return', Python functions implicitly return None.", "return না থাকলে পাইথন None রিটার্ন করে।", "return न होने पर पायथन None लौटाता है।")
                            ),
                            ExerciseQuestion(
                                id = "py_l3_q3",
                                type = ExerciseType.WRITE_PROGRAM,
                                prompt = LocalizedText(
                                    "Write a Python line that prints the sum of 15 and 25:",
                                    "15 এবং 25 এর যোগফল প্রিন্ট করার পাইথন কোড লিখুন:",
                                    "15 और 25 का योग प्रिंट करने वाला पायथन कोड लिखें:"
                                ),
                                codeSnippet = "# Print 15 + 25",
                                correctAnswer = "print(15 + 25)",
                                acceptablePatterns = listOf("print(15+25)", "print(15 + 25)", "print(40)"),
                                hint = LocalizedText("Use print(15 + 25)", "print(15 + 25) ব্যবহার করুন", "print(15 + 25) का उपयोग करें"),
                                explanation = LocalizedText("print(15 + 25) outputs 40.", "print(15 + 25) কনসোলে 40 দেখায়।", "print(15 + 25) आउटपुट 40 देता है।")
                            )
                        )
                    )
                )
            )
        )
    )

    private fun javascriptCourse() = standardLanguageCourse(
        id = "js_beg",
        title = LocalizedText("JavaScript", "জাভাস্ক্রিপ্ট (JS)", "जावास्क्रिप्ट (JS)"),
        subtitle = LocalizedText("Variables, functions, arrays & interactive logic", "ভ্যারিয়েবল, ফাংশন, অ্যারে ও লজিক", "वेरिएबल्स, फ़ंक्शंस और लॉजिक"),
        langKey = "javascript",
        color = 0xFFF59E0B,
        lesson1Title = LocalizedText("let, const & console.log", "let, const ও console.log", "let, const और console.log"),
        lesson1Code = "const lang = \"JS\";\nlet xp = 10;\nconsole.log(lang, xp + 5);",
        lesson1Out = "JS 15",
        q1Prompt = LocalizedText("Which keyword declares a constant that cannot be reassigned?", "কোন কীওয়ার্ড অপরিবর্তনীয় মান ঘোষণা করে?", "अपरिवर्तनीय मान घोषित करने का कीवर्ड कौन सा है?"),
        q1Opts = listOf("const", "var", "let", "static"),
        q1Ans = "const",
        lesson2Title = LocalizedText("Arrow Functions & Arrays", "অ্যারো ফাংশন ও অ্যারে", "ऐरो फ़ंक्शंस और ऐरे"),
        lesson2Code = "const nums = [2, 4, 6];\nconst doubled = nums.map(n => n * 2);\nconsole.log(doubled);",
        lesson2Out = "[ 4, 8, 12 ]",
        q2Prompt = LocalizedText("Predict the output of [1, 2, 3].length:", "[1, 2, 3].length এর আউটপুট কত?", "[1, 2, 3].length का आउटपुट क्या होगा?"),
        q2Opts = listOf("3", "2", "4", "undefined"),
        q2Ans = "3"
    )

    private fun htmlCourse() = standardLanguageCourse(
        id = "html_beg",
        title = LocalizedText("HTML", "এইচটিএমএল (HTML)", "एचटीएमएल (HTML)"),
        subtitle = LocalizedText("Semantic tags, links, images & forms", "ট্যাগ, লিংক, ছবি ও ফর্ম তৈরি", "सेमैंटिक टैग्स, लिंक और फ़ॉर्म"),
        langKey = "html",
        color = 0xFFEF4444,
        lesson1Title = LocalizedText("Headings, Paragraphs & Links", "হেডিং, প্যারাগ্রাফ ও লিংক", "हेडिंग, पैराग्राफ और लिंक"),
        lesson1Code = "<h1>CodeLingo</h1>\n<p>Learn Web Dev!</p>\n<a href=\"#start\">Start</a>",
        lesson1Out = "CodeLingo\nLearn Web Dev!\nStart (Link)",
        q1Prompt = LocalizedText("Which HTML tag creates the largest heading?", "সবচেয়ে বড় হেডিং তৈরির HTML ট্যাগ কোনটি?", "सबसे बड़ी हेडिंग के लिए कौन-सा HTML टैग है?"),
        q1Opts = listOf("<h1>", "<h6>", "<head>", "<title>"),
        q1Ans = "<h1>",
        lesson2Title = LocalizedText("Lists, Images & Buttons", "লিস্ট, ছবি ও বাটন", "लिस्ट, इमेज और बटन"),
        lesson2Code = "<ul>\n  <li>HTML</li>\n  <li>CSS</li>\n</ul>",
        lesson2Out = "• HTML\n• CSS",
        q2Prompt = LocalizedText("Which attribute sets the destination URL of an <a> tag?", "<a> ট্যাগে লিংকের ঠিকানা কোন অ্যাট্রিবিউটে থাকে?", "<a> टैग में URL किस एट्रिब्यूट में लिखा जाता है?"),
        q2Opts = listOf("href", "src", "link", "url"),
        q2Ans = "href"
    )

    private fun cssCourse() = standardLanguageCourse(
        id = "css_beg",
        title = LocalizedText("CSS", "সিএসএস (CSS)", "सीएसएस (CSS)"),
        subtitle = LocalizedText("Colors, box model, Flexbox & responsive styling", "রঙ, বক্স মডেল ও ফ্লেক্সবক্স", "रंग, बॉक्स मॉडल और फ़्लेक्सबॉक्स"),
        langKey = "html",
        color = 0xFF06B6D4,
        lesson1Title = LocalizedText("Selectors & Box Model", "সিলেক্টর ও বক্স মডেল", "सिलेक्टर्स और बॉक्स मॉडल"),
        lesson1Code = ".card {\n  padding: 16px;\n  border-radius: 12px;\n  background: #10b981;\n}",
        lesson1Out = "Styled card with 16px padding & rounded corners",
        q1Prompt = LocalizedText("Which CSS property creates space INSIDE a border?", "বর্ডারের ভেতরের ফাঁকা জায়গা কোন প্রোপার্টি দেয়?", "बॉर्डर के अंदर की जगह किस प्रॉपर्टी से बनती है?"),
        q1Opts = listOf("padding", "margin", "gap", "spacing"),
        q1Ans = "padding",
        lesson2Title = LocalizedText("Flexbox Layout", "ফ্লেক্সবক্স লেআউট", "फ़्लेक्सबॉक्स लेआउट"),
        lesson2Code = ".row {\n  display: flex;\n  justify-content: center;\n}",
        lesson2Out = "Items centered horizontally",
        q2Prompt = LocalizedText("Which value activates Flexbox on a container?", "কোন মান দিলে কন্টেইনারে ফ্লেক্সবক্স চালু হয়?", "कंटेनर में फ़्लेक्सबॉक्स चालू करने का मान क्या है?"),
        q2Opts = listOf("display: flex;", "position: flex;", "align: flex;", "float: flex;"),
        q2Ans = "display: flex;"
    )

    private fun cCourse() = standardLanguageCourse(
        id = "c_beg",
        title = LocalizedText("C", "সি প্রোগ্রামিং (C)", "सी भाषा (C)"),
        subtitle = LocalizedText("Pointers, memory, printf & structured loops", "পয়েন্টার, printf ও লুপ", "पॉइंटर्स, printf और लूप्स"),
        langKey = "c",
        color = 0xFF6366F1,
        lesson1Title = LocalizedText("stdio.h & printf", "stdio.h ও printf", "stdio.h और printf"),
        lesson1Code = "#include <stdio.h>\nint main() {\n  printf(\"XP: %d\\n\", 50);\n  return 0;\n}",
        lesson1Out = "XP: 50",
        q1Prompt = LocalizedText("Which format specifier prints an integer in printf?", "printf-এ পূর্ণসংখ্যা প্রিন্ট করতে কোনটি ব্যবহৃত হয়?", "printf में पूर्णांक प्रिंट करने के लिए क्या उपयोग होता है?"),
        q1Opts = listOf("%d", "%s", "%c", "%f"),
        q1Ans = "%d",
        lesson2Title = LocalizedText("Loops & Arrays in C", "সি-তে লুপ ও অ্যারে", "C में लूप और ऐरे"),
        lesson2Code = "int arr[3] = {10, 20, 30};\nprintf(\"%d\", arr[1]);",
        lesson2Out = "20",
        q2Prompt = LocalizedText("What is the index of the first element in a C array?", "C অ্যারের প্রথম উপাদানের ইনডেক্স কত?", "C ऐरे के पहले तत्व का इंडेक्स क्या होता है?"),
        q2Opts = listOf("0", "1", "-1", "null"),
        q2Ans = "0"
    )

    private fun cppCourse() = standardLanguageCourse(
        id = "cpp_beg",
        title = LocalizedText("C++", "সি++ (C++)", "सी++ (C++)"),
        subtitle = LocalizedText("std::cout, vectors, references & fast algorithms", "std::cout, ভেক্টর ও রেফারেন্স", "std::cout, वेक्टर्स और तेज़ एल्गोरिद्म"),
        langKey = "cpp",
        color = 0xFF3B82F6,
        lesson1Title = LocalizedText("iostream & Vectors", "iostream ও ভেক্টর", "iostream और वेक्टर्स"),
        lesson1Code = "#include <iostream>\nint main() {\n  std::cout << \"C++ Ready\" << std::endl;\n}",
        lesson1Out = "C++ Ready",
        q1Prompt = LocalizedText("Which header provides std::cout in C++?", "C++-এ std::cout কোন হেডার ফাইলে থাকে?", "C++ में std::cout किस हेडर में होता है?"),
        q1Opts = listOf("<iostream>", "<stdio.h>", "<vector>", "<string>"),
        q1Ans = "<iostream>",
        lesson2Title = LocalizedText("std::vector & Range-for", "std::vector ও লুপ", "std::vector और लूप"),
        lesson2Code = "std::vector<int> v = {1, 2, 3};\nfor (int x : v) std::cout << x;",
        lesson2Out = "123",
        q2Prompt = LocalizedText("Which method appends an element to a std::vector?", "std::vector-এ নতুন মান যোগ করার মেথড কোনটি?", "std::vector के अंत में मान जोड़ने का मेथड कौन सा है?"),
        q2Opts = listOf("push_back()", "append()", "add()", "insertLast()"),
        q2Ans = "push_back()"
    )

    private fun javaCourse() = standardLanguageCourse(
        id = "java_beg",
        title = LocalizedText("Java", "জাভা (Java)", "जावा (Java)"),
        subtitle = LocalizedText("Classes, methods, strong typing & collections", "ক্লাস, মেথড ও স্ট্রং টাইপিং", "क्लासेस, मेथड्स और कलेक्शंस"),
        langKey = "java",
        color = 0xFFEA580C,
        lesson1Title = LocalizedText("Main Class & Output", "মেইন ক্লাস ও আউটপুট", "मेन क्लास और आउटपुट"),
        lesson1Code = "public class Main {\n  public static void main(String[] args) {\n    System.out.println(\"Java!\");\n  }\n}",
        lesson1Out = "Java!",
        q1Prompt = LocalizedText("Every Java application begins executing in which method?", "প্রতিটি জাভা অ্যাপ কোন মেথড থেকে শুরু হয়?", "हर जावा प्रोग्राम किस मेथड से शुरू होता है?"),
        q1Opts = listOf("main", "start", "init", "run"),
        q1Ans = "main",
        lesson2Title = LocalizedText("Strings & Loops", "স্ট্রিং ও লুপ", "स्ट्रिंग्स और लूप्स"),
        lesson2Code = "String s = \"Code\";\nSystem.out.println(s.length());",
        lesson2Out = "4",
        q2Prompt = LocalizedText("Which Java type holds true or false?", "কোন জাভা টাইপ true বা false সংরক্ষণ করে?", "कौन सा जावा डेटा टाइप true या false सहेजता है?"),
        q2Opts = listOf("boolean", "bool", "bit", "flag"),
        q2Ans = "boolean"
    )

    private fun phpCourse() = standardLanguageCourse(
        id = "php_beg",
        title = LocalizedText("PHP", "পিএইচপি (PHP)", "पीएचपी (PHP)"),
        subtitle = LocalizedText("Server-side scripting, arrays & web forms", "সার্ভার-সাইড স্ক্রিপ্টিং ও অ্যারে", "सर्वर-साइड स्क्रिप्टिंग और ऐरे"),
        langKey = "php",
        color = 0xFF8B5CF6,
        lesson1Title = LocalizedText("PHP Tags & Variables", "PHP ট্যাগ ও ভ্যারিয়েবল", "PHP टैग्स और वेरिएबल्स"),
        lesson1Code = "<?php\n\$user = \"Riya\";\necho \"Hi, \" . \$user;\n?>",
        lesson1Out = "Hi, Riya",
        q1Prompt = LocalizedText("Every PHP variable name must start with which symbol?", "PHP ভ্যারিয়েবলের শুরুতে কোন চিহ্ন থাকে?", "PHP वेरिएबल किस चिह्न से शुरू होता है?"),
        q1Opts = listOf("$", "@", "#", "%"),
        q1Ans = "$",
        lesson2Title = LocalizedText("Associative Arrays", "অ্যাসোসিয়েটিভ অ্যারে", "एसोसिएटिव ऐरे"),
        lesson2Code = "<?php\n\$xp = [\"py\" => 90];\necho \$xp[\"py\"];\n?>",
        lesson2Out = "90",
        q2Prompt = LocalizedText("Which operator concatenates two strings in PHP?", "PHP-তে দুটি স্ট্রিং জোড়া দিতে কোন চিহ্ন ব্যবহৃত হয়?", "PHP में दो स्ट्रिंग जोड़ने का ऑपरेटर क्या है?"),
        q2Opts = listOf(".", "+", "&", "::"),
        q2Ans = "."
    )

    private fun sqlCourse() = standardLanguageCourse(
        id = "sql_beg",
        title = LocalizedText("SQL", "এসকিউএল (SQL)", "एसक्यूएल (SQL)"),
        subtitle = LocalizedText("SELECT, WHERE, JOINs & relational queries", "SELECT, WHERE ও ডেটাবেজ কুয়েরি", "SELECT, WHERE और रिलेशनल क्वेरीज़"),
        langKey = "sql",
        color = 0xFF14B8A6,
        lesson1Title = LocalizedText("SELECT & WHERE Filtering", "SELECT ও WHERE ফিল্টারিং", "SELECT और WHERE फ़िल्टरिंग"),
        lesson1Code = "SELECT name, xp FROM learners\nWHERE xp >= 100\nORDER BY xp DESC;",
        lesson1Out = "Top learners with XP >= 100",
        q1Prompt = LocalizedText("Which SQL clause filters rows matching a condition?", "কোন SQL ক্লজ শর্ত অনুযায়ী সারি ফিল্টার করে?", "कौन सा SQL क्लॉज़ शर्त के अनुसार पंक्तियाँ फ़िल्टर करता है?"),
        q1Opts = listOf("WHERE", "FILTER", "WHEN", "HAVING"),
        q1Ans = "WHERE",
        lesson2Title = LocalizedText("Aggregate Functions & GROUP BY", "গ্রুপিং ও গণনা", "एग्रीगेट फ़ंक्शंस और GROUP BY"),
        lesson2Code = "SELECT course, COUNT(*) AS total\nFROM progress\nGROUP BY course;",
        lesson2Out = "Course counts grouped cleanly",
        q2Prompt = LocalizedText("Which SQL function counts matching rows?", "কোন SQL ফাংশন সারির সংখ্যা গণনা করে?", "कौन सा SQL फ़ंक्शन पंक्तियों की गिनती करता है?"),
        q2Opts = listOf("COUNT()", "SUM()", "TOTAL()", "LEN()"),
        q2Ans = "COUNT()"
    )

    internal fun standardLanguageCourse(
        id: String,
        title: LocalizedText,
        subtitle: LocalizedText,
        langKey: String,
        color: Long,
        level: CourseLevel = CourseLevel.BEGINNER,
        lesson1Title: LocalizedText,
        lesson1Code: String,
        lesson1Out: String,
        q1Prompt: LocalizedText,
        q1Opts: List<String>,
        q1Ans: String,
        lesson2Title: LocalizedText,
        lesson2Code: String,
        lesson2Out: String,
        q2Prompt: LocalizedText,
        q2Opts: List<String>,
        q2Ans: String
    ): Course = Course(
        id = id,
        title = title,
        subtitle = subtitle,
        level = level,
        languageKey = langKey,
        accentColorHex = color,
        units = listOf(
            CourseUnit(
                id = "${id}_u1",
                title = LocalizedText("Unit 1: Core Foundations", "ইউনিট ১: মূল ভিত্তি", "यूनिट 1: मुख्य आधार"),
                description = subtitle,
                lessons = listOf(
                    Lesson(
                        id = "${id}_l1",
                        courseId = id,
                        unitId = "${id}_u1",
                        orderIndex = 0,
                        nodeType = LessonNodeType.STANDARD,
                        title = lesson1Title,
                        intro = subtitle,
                        explanation = LocalizedText(
                            "Study the syntax carefully in the example below, then solve the interactive challenges.",
                            "নিচের কোড উদাহরণটি ভালোভাবে দেখুন এবং তারপর অনুশীলন করুন।",
                            "नीचे दिए गए कोड उदाहरण को ध्यान से पढ़ें और प्रश्न हल करें।"
                        ),
                        stepByStep = listOf(
                            LocalizedText("1. Read the structure and keywords in the example", "১. উদাহরণের কীওয়ার্ড ও গঠন দেখুন", "1. उदाहरण में कीवर्ड और संरचना देखें"),
                            LocalizedText("2. Trace the expected output line by line", "২. লাইন বাই লাইন আউটপুট মিলিয়ে নিন", "2. लाइन-दर-लाइन आउटपुट समझें")
                        ),
                        codeExample = lesson1Code,
                        expectedOutput = lesson1Out,
                        xpReward = 10,
                        gemsReward = 5,
                        questions = listOf(
                            ExerciseQuestion(
                                id = "${id}_l1_q1",
                                type = ExerciseType.MULTIPLE_CHOICE,
                                prompt = q1Prompt,
                                options = q1Opts,
                                correctAnswer = q1Ans,
                                explanation = LocalizedText("Correct answer: $q1Ans", "সঠিক উত্তর: $q1Ans", "सही उत्तर: $q1Ans")
                            ),
                            ExerciseQuestion(
                                id = "${id}_l1_q2",
                                type = ExerciseType.PREDICT_OUTPUT,
                                prompt = LocalizedText("What does this code example produce?", "এই কোড উদাহরণের আউটপুট কী?", "इस कोड उदाहरण का आउटपुट क्या है?"),
                                codeSnippet = lesson1Code,
                                options = listOf(lesson1Out, "Syntax Error", "null", "0"),
                                correctAnswer = lesson1Out,
                                explanation = LocalizedText("Tracing the code gives: $lesson1Out", "আউটপুট হবে: $lesson1Out", "आउटपुट होगा: $lesson1Out")
                            )
                        )
                    ),
                    Lesson(
                        id = "${id}_l2",
                        courseId = id,
                        unitId = "${id}_u1",
                        orderIndex = 1,
                        nodeType = LessonNodeType.CHECKPOINT,
                        title = lesson2Title,
                        intro = LocalizedText("Checkpoint lesson testing practical syntax mastery.", "প্র্যাকটিক্যাল সিনট্যাক্স যাচাইয়ের চেকপয়েন্ট।", "व्यावहारिक सिंटैक्स जाँचने का चेकपॉइंट।"),
                        explanation = LocalizedText("Apply the core pattern from this unit and verify edge cases.", "ইউনিটের মূল প্যাটার্নটি এখানে প্রয়োগ করুন।", "इस यूनिट के मुख्य पैटर्न को लागू करें।"),
                        stepByStep = listOf(
                            LocalizedText("1. Examine the code snippet structure", "১. কোড স্নিপেটটি বিশ্লেষণ করুন", "1. कोड स्निपेट का विश्लेषण करें"),
                            LocalizedText("2. Complete both the quiz and debugging check", "২. কুইজ ও ডিবাগিং শেষ করুন", "2. क्विज़ और डीबगिंग पूरा करें")
                        ),
                        codeExample = lesson2Code,
                        expectedOutput = lesson2Out,
                        xpReward = 15,
                        gemsReward = 7,
                        questions = listOf(
                            ExerciseQuestion(
                                id = "${id}_l2_q1",
                                type = ExerciseType.MULTIPLE_CHOICE,
                                prompt = q2Prompt,
                                options = q2Opts,
                                correctAnswer = q2Ans,
                                explanation = LocalizedText("Correct answer: $q2Ans", "সঠিক উত্তর: $q2Ans", "सही उत्तर: $q2Ans")
                            ),
                            ExerciseQuestion(
                                id = "${id}_l2_q2",
                                type = ExerciseType.TRUE_FALSE,
                                prompt = LocalizedText("True or False: Clean syntax and consistent structure prevent runtime bugs.", "সত্য না মিথ্যা: পরিষ্কার সিনট্যাক্স রানটাইম বাগ কমায়।", "सत्य या असत्य: साफ़ सिंटैक्स रनटाइम बग रोकता है।"),
                                options = listOf("True", "False"),
                                correctAnswer = "True",
                                explanation = LocalizedText("Readable, valid syntax is essential in ${title.en}.", "${title.en}-এ সঠিক সিনট্যাক্স অত্যন্ত জরুরি।", "${title.en} में सही सिंटैक्स बेहद ज़रूरी है।")
                            )
                        )
                    ),
                    Lesson(
                        id = "${id}_boss",
                        courseId = id,
                        unitId = "${id}_u1",
                        orderIndex = 2,
                        nodeType = LessonNodeType.BOSS,
                        title = LocalizedText("Boss: ${title.en} Mastery", "বস: ${title.bn} মাস্টারি", "बॉस: ${title.hi} मास्टरी"),
                        intro = LocalizedText("Final unit boss challenge to earn your ${title.en} certificate!", "${title.bn} সার্টিফিকেট পেতে চূড়ান্ত বস চ্যালেঞ্জ!", "${title.hi} सर्टिफिकेट पाने के लिए अंतिम बॉस चैलेंज!"),
                        explanation = LocalizedText("Combine everything learned in ${title.en} to pass the Boss Challenge.", "সবগুলো ধারণা একসাথে ব্যবহার করে বস চ্যালেঞ্জ জিতুন।", "सभी अवधारणाओं को जोड़कर बॉस चैलेंज पास करें।"),
                        stepByStep = listOf(
                            LocalizedText("1. Match key concepts accurately", "১. মূল কনসেপ্টগুলো মেলান", "1. मुख्य अवधारणाएँ मिलाएँ"),
                            LocalizedText("2. Verify the output and fix the bug", "২. আউটপুট যাচাই ও বাগ ঠিক করুন", "2. आउटपुट जाँचें और बग सुधारें")
                        ),
                        codeExample = lesson2Code,
                        expectedOutput = lesson2Out,
                        xpReward = 25,
                        gemsReward = 15,
                        questions = listOf(
                            ExerciseQuestion(
                                id = "${id}_boss_q1",
                                type = ExerciseType.MULTIPLE_CHOICE,
                                prompt = q1Prompt,
                                options = q1Opts,
                                correctAnswer = q1Ans,
                                explanation = LocalizedText("Mastered: $q1Ans", "সঠিক: $q1Ans", "सही: $q1Ans")
                            ),
                            ExerciseQuestion(
                                id = "${id}_boss_q2",
                                type = ExerciseType.MULTIPLE_CHOICE,
                                prompt = q2Prompt,
                                options = q2Opts,
                                correctAnswer = q2Ans,
                                explanation = LocalizedText("Mastered: $q2Ans", "সঠিক: $q2Ans", "सही: $q2Ans")
                            )
                        )
                    )
                )
            )
        )
    )
}
