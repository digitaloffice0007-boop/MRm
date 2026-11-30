package com.example.data.remote

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

enum class PlaygroundLanguage(
    val id: String,
    val label: String,
    val pistonLanguage: String,
    val pistonVersion: String,
    val fileName: String,
    val isWebPreview: Boolean = false,
    val starterCode: String,
    val samples: List<Pair<String, String>>
) {
    PYTHON(
        id = "python",
        label = "Python 3",
        pistonLanguage = "python",
        pistonVersion = "3.10.0",
        fileName = "main.py",
        starterCode = """
            def greet(name):
                return f"Hello, {name}! Welcome to CodeLingo."

            for i in range(1, 4):
                print(f"Level {i}:", greet("Coder"))
        """.trimIndent(),
        samples = listOf(
            "Fibonacci Sequence" to """
                def fib(n):
                    a, b = 0, 1
                    res = []
                    for _ in range(n):
                        res.append(a)
                        a, b = b, a + b
                    return res

                print("First 8 Fibonacci:", fib(8))
            """.trimIndent(),
            "List Comprehension" to """
                nums = [1, 2, 3, 4, 5, 6]
                evens_squared = [x * x for x in nums if x % 2 == 0]
                print("Squared evens:", evens_squared)
            """.trimIndent()
        )
    ),
    JAVASCRIPT(
        id = "javascript",
        label = "JavaScript",
        pistonLanguage = "javascript",
        pistonVersion = "18.15.0",
        fileName = "index.js",
        starterCode = """
            const languages = ["Python", "JavaScript", "TypeScript", "C++"];
            const filtered = languages.filter(lang => lang.length > 3);
            console.log("CodeLingo Tracks:", filtered.join(" -> "));
        """.trimIndent(),
        samples = listOf(
            "Async & Promises" to """
                const doubleAfter = (n) => Promise.resolve(n * 2);
                doubleAfter(21).then(val => console.log("Result:", val));
            """.trimIndent(),
            "Array Reduce" to """
                const scores = [10, 20, 15, 30];
                const total = scores.reduce((acc, s) => acc + s, 0);
                console.log("Total XP:", total);
            """.trimIndent()
        )
    ),
    HTML_WEB(
        id = "html",
        label = "HTML/CSS/JS",
        pistonLanguage = "html",
        pistonVersion = "web",
        fileName = "index.html",
        isWebPreview = true,
        starterCode = """
            <!DOCTYPE html>
            <html>
            <head>
              <style>
                body {
                  font-family: sans-serif;
                  background: #0f172a;
                  color: #f8fafc;
                  display: flex;
                  justify-content: center;
                  align-items: center;
                  min-height: 90vh;
                  margin: 0;
                }
                .card {
                  background: #1e293b;
                  padding: 24px;
                  border-radius: 16px;
                  border: 2px solid #10b981;
                  text-align: center;
                }
                button {
                  background: #10b981;
                  color: #022c22;
                  border: none;
                  padding: 10px 20px;
                  border-radius: 10px;
                  font-weight: bold;
                  cursor: pointer;
                }
              </style>
            </head>
            <body>
              <div class="card">
                <h2>CodeLingo Live Web</h2>
                <p id="xp">XP: 0</p>
                <button onclick="addXp()">Earn +10 XP</button>
              </div>
              <script>
                let xp = 0;
                function addXp() {
                  xp += 10;
                  document.getElementById('xp').innerText = 'XP: ' + xp;
                }
              </script>
            </body>
            </html>
        """.trimIndent(),
        samples = listOf(
            "Gradient Profile Card" to """
                <div style="font-family:sans-serif;padding:24px;background:linear-gradient(135deg,#064e3b,#0f172a);color:white;border-radius:16px;">
                  <h3>Frontend Track</h3>
                  <p>HTML5 + CSS Grid + Live JS DOM</p>
                </div>
            """.trimIndent()
        )
    ),
    CPP(
        id = "cpp",
        label = "C++",
        pistonLanguage = "c++",
        pistonVersion = "10.2.0",
        fileName = "main.cpp",
        starterCode = """
            #include <iostream>
            #include <vector>

            int main() {
                std::vector<int> xp = {10, 20, 30};
                int sum = 0;
                for (int x : xp) sum += x;
                std::cout << "Total C++ XP: " << sum << std::endl;
                return 0;
            }
        """.trimIndent(),
        samples = listOf(
            "Pointers & References" to """
                #include <iostream>
                void boost(int &score) { score += 50; }
                int main() {
                    int s = 100;
                    boost(s);
                    std::cout << "Boosted: " << s << std::endl;
                    return 0;
                }
            """.trimIndent()
        )
    ),
    C(
        id = "c",
        label = "C",
        pistonLanguage = "c",
        pistonVersion = "10.2.0",
        fileName = "main.c",
        starterCode = """
            #include <stdio.h>

            int main() {
                for (int i = 1; i <= 3; i++) {
                    printf("Step %d ready\n", i);
                }
                return 0;
            }
        """.trimIndent(),
        samples = emptyList()
    ),
    JAVA(
        id = "java",
        label = "Java",
        pistonLanguage = "java",
        pistonVersion = "15.0.2",
        fileName = "Main.java",
        starterCode = """
            public class Main {
                public static void main(String[] args) {
                    System.out.println("CodeLingo Java Sandbox Ready!");
                }
            }
        """.trimIndent(),
        samples = emptyList()
    ),
    TYPESCRIPT(
        id = "typescript",
        label = "TypeScript",
        pistonLanguage = "typescript",
        pistonVersion = "5.0.3",
        fileName = "main.ts",
        starterCode = """
            interface Learner {
              name: string;
              xp: number;
            }
            const user: Learner = { name: "Ada", xp: 120 };
            console.log(`${'$'}{user.name} has ${'$'}{user.xp} XP`);
        """.trimIndent(),
        samples = emptyList()
    ),
    PHP(
        id = "php",
        label = "PHP",
        pistonLanguage = "php",
        pistonVersion = "8.2.3",
        fileName = "main.php",
        starterCode = """
            <?php
            ${'$'}skills = ["PHP", "SQL", "APIs"];
            echo "Learning: " . implode(", ", ${'$'}skills) . "\n";
            ?>
        """.trimIndent(),
        samples = emptyList()
    ),
    SQL(
        id = "sql",
        label = "SQL (SQLite)",
        pistonLanguage = "sqlite3",
        pistonVersion = "3.36.0",
        fileName = "query.sql",
        starterCode = """
            CREATE TABLE learners (id INT, name TEXT, xp INT);
            INSERT INTO learners VALUES (1, 'Amina', 240), (2, 'Rohan', 310);
            SELECT name, xp FROM learners ORDER BY xp DESC;
        """.trimIndent(),
        samples = emptyList()
    )
}

data class CodeExecutionResult(
    val success: Boolean,
    val stdout: String,
    val stderr: String,
    val exitCode: Int?,
    val errorMessage: String? = null
)

class CodeExecutionService {
    private val client = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .writeTimeout(12, TimeUnit.SECONDS)
        .build()

    suspend fun executeCode(language: PlaygroundLanguage, sourceCode: String): CodeExecutionResult =
        withContext(Dispatchers.IO) {
            if (language.isWebPreview) {
                return@withContext CodeExecutionResult(
                    success = true,
                    stdout = "Rendered live in Web Preview.",
                    stderr = "",
                    exitCode = 0
                )
            }
            try {
                val payload = JSONObject().apply {
                    put("language", language.pistonLanguage)
                    put("version", language.pistonVersion)
                    put(
                        "files",
                        JSONArray().put(
                            JSONObject().apply {
                                put("name", language.fileName)
                                put("content", sourceCode)
                            }
                        )
                    )
                    put("run_timeout", 5000)
                    put("compile_timeout", 10000)
                }

                val request = Request.Builder()
                    .url("https://emkc.org/api/v2/piston/execute")
                    .post(payload.toString().toRequestBody("application/json; charset=utf-8".toMediaType()))
                    .build()

                client.newCall(request).execute().use { response ->
                    val bodyStr = response.body?.string().orEmpty()
                    if (!response.isSuccessful) {
                        return@withContext CodeExecutionResult(
                            success = false,
                            stdout = "",
                            stderr = "",
                            exitCode = response.code,
                            errorMessage = "Sandbox HTTP ${response.code}: ${bodyStr.take(240)}"
                        )
                    }
                    val json = JSONObject(bodyStr)
                    val compileObj = json.optJSONObject("compile")
                    val runObj = json.optJSONObject("run")
                    val compileErr = compileObj?.optString("stderr").orEmpty()
                    val stdout = runObj?.optString("stdout").orEmpty()
                    val stderr = listOf(compileErr, runObj?.optString("stderr").orEmpty())
                        .filter { it.isNotBlank() }
                        .joinToString("\n")
                    val exitCode = runObj?.optInt("code", 0) ?: 0
                    CodeExecutionResult(
                        success = exitCode == 0 && stderr.isBlank(),
                        stdout = stdout,
                        stderr = stderr,
                        exitCode = exitCode
                    )
                }
            } catch (e: Exception) {
                CodeExecutionResult(
                    success = false,
                    stdout = "",
                    stderr = "",
                    exitCode = null,
                    errorMessage = "Sandbox execution unavailable (${e.localizedMessage ?: "Network error"}). Check connection and try again."
                )
            }
        }
}
