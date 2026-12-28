package com.studyquest.app.engine

import com.studyquest.app.model.CodeStep
import com.studyquest.app.model.CodeWalkthroughData
import com.studyquest.app.model.CourseDungeon
import com.studyquest.app.model.DungeonFloor
import com.studyquest.app.model.Flashcard
import com.studyquest.app.model.LearningModule
import com.studyquest.app.model.MatchPair
import com.studyquest.app.model.MaterialType
import com.studyquest.app.model.MiniGameData
import com.studyquest.app.model.MiniGameType
import com.studyquest.app.model.MythStatement
import com.studyquest.app.model.QuizQuestion
import com.studyquest.app.model.RuneBlank
import com.studyquest.app.model.VisualAnimationData
import com.studyquest.app.model.VisualNode
import com.studyquest.app.model.VisualStep
import com.studyquest.app.model.VisualType

/**
 * Built-in rich Computer Science demo Dungeons showcasing:
 * - Real-time Binary Search Tree + Line-by-Line Code Walkthrough + Memory Watch
 * - Stack/Array Memory Animation
 * - Animated HTTP Request-Response Flow
 * - All 4 playable Mini-Games
 */
object DemoMaterials {

    fun demoAlgoritmaDungeon(): CourseDungeon {
        val bstNodes = listOf(
            VisualNode("20", "20", "Root"),
            VisualNode("10", "10", "Kiri", parentId = "20", side = "L"),
            VisualNode("30", "30", "Kanan", parentId = "20", side = "R"),
            VisualNode("5", "5", "Leaf", parentId = "10", side = "L"),
            VisualNode("15", "15", "Leaf", parentId = "10", side = "R"),
            VisualNode("25", "25", "Leaf", parentId = "30", side = "L"),
            VisualNode("35", "35", "Leaf", parentId = "30", side = "R")
        )

        val bstVisual = VisualAnimationData(
            type = VisualType.TREE,
            title = "Live Binary Search Tree — Inorder Traversal",
            nodes = bstNodes,
            steps = listOf(
                VisualStep("Mulai dari Root (20)", "Traversal Inorder selalu dimulai dari Root 20, lalu masuk ke cabang kiri dulu.", "20", emptyList(), "node"),
                VisualStep("Turun ke Anak Kiri (10)", "Pointer bergerak turun ke anak kiri 10 sebelum mencetak 20.", "10", emptyList(), "node"),
                VisualStep("Kunjungi Paling Kiri (5)", "Node 5 tidak punya anak kiri, maka angka 5 langsung dicetak pertama!", "5", listOf("5"), "print", listOf("5")),
                VisualStep("Kembali & Cetak 10", "Eksekusi naik ke node 10 lalu mencetak 10. Output mulai terurut!", "10", listOf("5", "10"), "print", listOf("5", "10")),
                VisualStep("Cabang Kanan 10 → Cetak 15", "Pointer pindah ke anak kanan 15 dan mencetak 15.", "15", listOf("5", "10", "15"), "print", listOf("5", "10", "15")),
                VisualStep("Cetak Root 20 & Cabang Kanan", "Setelah sub-pohon kiri selesai, 20 dicetak lalu berlanjut ke 25, 30, 35!", "30", listOf("5", "10", "15", "20", "25", "30", "35"), "done", listOf("5", "10", "15", "20", "25", "30", "35"))
            )
        )

        val bstHeap = listOf(
            com.studyquest.app.model.TutorHeapObject("n20", "Node", "20", mapOf("val" to "20", "left" to "ref:n10", "right" to "ref:n30")),
            com.studyquest.app.model.TutorHeapObject("n10", "Node", "10", mapOf("val" to "10", "left" to "ref:n5", "right" to "ref:n15")),
            com.studyquest.app.model.TutorHeapObject("n5", "Node", "5", mapOf("val" to "5", "left" to "null", "right" to "null")),
            com.studyquest.app.model.TutorHeapObject("n15", "Node", "15", mapOf("val" to "15", "left" to "null", "right" to "null")),
            com.studyquest.app.model.TutorHeapObject("n30", "Node", "30", mapOf("val" to "30", "left" to "ref:n25", "right" to "ref:n35"))
        )

        val bstCodeWalkthrough = CodeWalkthroughData(
            language = "Kotlin",
            title = "Python Tutor: Inorder Traversal (BST)",
            codeLines = listOf(
                "fun inorder(node: Node?) {",
                "    if (node == null) return",
                "    inorder(node.left)      // 1. Cabang KIRI",
                "    print(node.value)       // 2. Cetak AKTIF",
                "    inorder(node.right)     // 3. Cabang KANAN",
                "}"
            ),
            visualData = bstVisual,
            steps = listOf(
                CodeStep(
                    lineIndex = 0, prevLineIndex = -1,
                    title = "Panggil inorder(20)",
                    explanation = "Fungsi rekursif dimulai dari simpul akar (Root = 20). Frame inorder(20) masuk ke Call Stack menunjuk ke objek Node(20) di Heap.",
                    frames = listOf(
                        com.studyquest.app.model.TutorFrame("Global frame", mapOf("root" to "ref:n20"), false),
                        com.studyquest.app.model.TutorFrame("inorder(20)", mapOf("node" to "ref:n20"), true)
                    ),
                    heapObjects = bstHeap, activeVisualNodeId = "20"
                ),
                CodeStep(
                    lineIndex = 2, prevLineIndex = 1,
                    title = "Turun ke Kiri: 20 → 10",
                    explanation = "Baris 3 memanggil inorder(node.left). Frame inorder(10) ditumpuk di atas inorder(20) pada Call Stack!",
                    frames = listOf(
                        com.studyquest.app.model.TutorFrame("Global frame", mapOf("root" to "ref:n20"), false),
                        com.studyquest.app.model.TutorFrame("inorder(20)", mapOf("node" to "ref:n20"), false),
                        com.studyquest.app.model.TutorFrame("inorder(10)", mapOf("node" to "ref:n10"), true)
                    ),
                    heapObjects = bstHeap, activeVisualNodeId = "10"
                ),
                CodeStep(
                    lineIndex = 2, prevLineIndex = 2,
                    title = "Turun ke Paling Kiri: 10 → 5",
                    explanation = "Node 10 punya anak kiri (5), sehingga frame inorder(5) masuk ke puncak Call Stack menunjuk Node(5).",
                    frames = listOf(
                        com.studyquest.app.model.TutorFrame("inorder(20)", mapOf("node" to "ref:n20"), false),
                        com.studyquest.app.model.TutorFrame("inorder(10)", mapOf("node" to "ref:n10"), false),
                        com.studyquest.app.model.TutorFrame("inorder(5)", mapOf("node" to "ref:n5"), true)
                    ),
                    heapObjects = bstHeap, activeVisualNodeId = "5"
                ),
                CodeStep(
                    lineIndex = 1, prevLineIndex = 2,
                    title = "Base Case: 5.left == null",
                    explanation = "Anak kiri dari 5 adalah null. Baris 2 menghentikan rekursi cabang kiri dan mengembalikan kontrol ke frame inorder(5).",
                    frames = listOf(
                        com.studyquest.app.model.TutorFrame("inorder(10)", mapOf("node" to "ref:n10"), false),
                        com.studyquest.app.model.TutorFrame("inorder(5)", mapOf("node" to "ref:n5"), false),
                        com.studyquest.app.model.TutorFrame("inorder(null)", mapOf("node" to "null"), true)
                    ),
                    heapObjects = bstHeap, activeVisualNodeId = "5"
                ),
                CodeStep(
                    lineIndex = 3, prevLineIndex = 1,
                    title = "Cetak Node 5!",
                    explanation = "Baris 4 menjalankan print(node.value). Angka 5 muncul di Print Output dan Node 5 berubah hijau!",
                    frames = listOf(
                        com.studyquest.app.model.TutorFrame("inorder(20)", mapOf("node" to "ref:n20"), false),
                        com.studyquest.app.model.TutorFrame("inorder(10)", mapOf("node" to "ref:n10"), false),
                        com.studyquest.app.model.TutorFrame("inorder(5)", mapOf("node" to "ref:n5"), true)
                    ),
                    heapObjects = bstHeap, activeVisualNodeId = "5", visitedVisualNodeIds = listOf("5"), outputSoFar = listOf("5")
                ),
                CodeStep(
                    lineIndex = 3, prevLineIndex = 2,
                    title = "Frame inorder(5) Pop → Cetak 10",
                    explanation = "Frame inorder(5) selesai & keluar dari Call Stack! Eksekusi kembali ke inorder(10) lalu mencetak 10.",
                    frames = listOf(
                        com.studyquest.app.model.TutorFrame("inorder(20)", mapOf("node" to "ref:n20"), false),
                        com.studyquest.app.model.TutorFrame("inorder(10)", mapOf("node" to "ref:n10"), true)
                    ),
                    heapObjects = bstHeap, activeVisualNodeId = "10", visitedVisualNodeIds = listOf("5", "10"), outputSoFar = listOf("5", "10")
                ),
                CodeStep(
                    lineIndex = 4, prevLineIndex = 3,
                    title = "Cabang Kanan 10 → Cetak 15",
                    explanation = "Baris 5 memanggil inorder(15), mencetak 15, dan menuntaskan seluruh sub-pohon kiri dari Root 20!",
                    frames = listOf(
                        com.studyquest.app.model.TutorFrame("inorder(20)", mapOf("node" to "ref:n20"), false),
                        com.studyquest.app.model.TutorFrame("inorder(10)", mapOf("node" to "ref:n10"), false),
                        com.studyquest.app.model.TutorFrame("inorder(15)", mapOf("node" to "ref:n15"), true)
                    ),
                    heapObjects = bstHeap, activeVisualNodeId = "15", visitedVisualNodeIds = listOf("5", "10", "15"), outputSoFar = listOf("5", "10", "15")
                ),
                CodeStep(
                    lineIndex = 3, prevLineIndex = 2,
                    title = "Kembali ke Root 20 → Cetak 20",
                    explanation = "Semua cabang kiri selesai! Frame kembali ke inorder(20) dan mencetak angka 20.",
                    frames = listOf(
                        com.studyquest.app.model.TutorFrame("Global frame", mapOf("root" to "ref:n20"), false),
                        com.studyquest.app.model.TutorFrame("inorder(20)", mapOf("node" to "ref:n20"), true)
                    ),
                    heapObjects = bstHeap, activeVisualNodeId = "20", visitedVisualNodeIds = listOf("5", "10", "15", "20"), outputSoFar = listOf("5", "10", "15", "20")
                ),
                CodeStep(
                    lineIndex = 4, prevLineIndex = 3,
                    title = "Cabang Kanan (25, 30, 35) → Selesai!",
                    explanation = "Baris 5 memproses cabang kanan (25, 30, 35). Output terurut sempurna dari kecil ke besar!",
                    frames = listOf(
                        com.studyquest.app.model.TutorFrame("Global frame", mapOf("root" to "ref:n20", "status" to "selesai"), true)
                    ),
                    heapObjects = bstHeap, activeVisualNodeId = "30", visitedVisualNodeIds = listOf("5", "10", "15", "20", "25", "30", "35"), outputSoFar = listOf("5", "10", "15", "20", "25", "30", "35")
                )
            )
        )

        val stackVisual = VisualAnimationData(
            type = VisualType.ARRAY_STACK,
            title = "Animasi Stack (LIFO) — Push & Pop",
            nodes = listOf(
                VisualNode("s0", "Page A", "bawah"),
                VisualNode("s1", "Page B", "tengah"),
                VisualNode("s2", "Page C", "atas"),
                VisualNode("s3", "Page D", "TOP")
            ),
            steps = listOf(
                VisualStep("Push Page A", "Halaman A masuk pertama ke dasar tumpukan Stack.", "s0", emptyList(), "TOP"),
                VisualStep("Push Page B & C", "Setiap tombol klik link, halaman baru ditumpuk di atasnya.", "s2", listOf("s0", "s1"), "TOP"),
                VisualStep("Push Page D di Puncak", "Page D menjadi elemen paling atas (TOP).", "s3", listOf("s0", "s1", "s2"), "TOP"),
                VisualStep("Pop (Tombol Back!)", "Saat tekan Back, Page D yang terakhir masuk akan keluar pertama (LIFO)!", "s2", listOf("s0", "s1", "s2"), "TOP baru")
            )
        )

        val floor1 = DungeonFloor(
            floorNumber = 1,
            title = "Pertemuan 1: Stack & Queue",
            fileName = "ASD_Pertemuan1_Stack_Queue.pdf",
            materialType = MaterialType.PDF,
            summary = "Memahami struktur data linear Stack (LIFO) dan Queue (FIFO) beserta contoh penerapannya.",
            loreConnection = "Gerbang pertama Dungeon Algoritma & Struktur Data! Kuasai Stack sebelum masuk ke rekursi Tree di Floor 2.",
            selectedTopicsCount = 2,
            modules = listOf(
                LearningModule(
                    title = "Modul 1: Stack (LIFO) & Call Stack",
                    loreConnection = "Fondasi wajib untuk memahami tombol Undo/Back dan Call Stack pada rekursi.",
                    explanation = "Stack adalah struktur data linear dengan prinsip LIFO (Last In, First Out). Elemen yang terakhir dimasukkan lewat operasi push() adalah yang pertama dikeluarkan lewat operasi pop().",
                    analogy = "Seperti tumpukan piring bersih di kantin: kamu menaruh piring baru di paling atas, dan saat mau pakai juga ambil dari paling atas.",
                    keyTakeaways = listOf(
                        "Push menambah elemen di puncak (TOP) dengan kompleksitas O(1).",
                        "Pop menghapus elemen paling atas (TOP) dalam O(1).",
                        "Dipakai oleh sistem operasi untuk Call Stack fungsi rekursif."
                    ),
                    visualAnimation = stackVisual,
                    miniGame = MiniGameData(
                        type = MiniGameType.CONCEPT_MATCH,
                        instruction = "Jodohkan konsep struktur data dengan analoginya!",
                        matchPairs = listOf(
                            MatchPair(term = "Stack (LIFO)", definition = "Tumpukan piring: terakhir masuk, pertama keluar"),
                            MatchPair(term = "Queue (FIFO)", definition = "Antrean kasir: pertama datang, pertama dilayani"),
                            MatchPair(term = "Push()", definition = "Menambahkan elemen baru ke puncak Stack"),
                            MatchPair(term = "Pop()", definition = "Mengambil & menghapus elemen paling atas Stack")
                        )
                    )
                )
            ),
            miniBossQuestions = listOf(
                QuizQuestion(
                    question = "Jika kita melakukan push(10), push(20), push(30) lalu pop(), angka mana yang keluar pertama?",
                    options = listOf("30", "10", "20", "Error"),
                    correctIndex = 0,
                    explanation = "Stack menganut LIFO (Last In First Out), jadi 30 yang terakhir masuk keluar duluan."
                ),
                QuizQuestion(
                    question = "Berapa kompleksitas waktu operasi push() dan pop() pada Stack?",
                    options = listOf("O(1)", "O(n)", "O(log n)", "O(n^2)"),
                    correctIndex = 0,
                    explanation = "Push dan pop hanya mengakses ujung TOP sehingga selalu konstan O(1)."
                )
            ),
            flashcards = listOf(
                Flashcard("Apa kepanjangan LIFO pada Stack?", "Last In, First Out — data terakhir yang masuk keluar paling awal."),
                Flashcard("Apa contoh nyata Stack di komputer?", "Fitur Undo/Redo, riwayat Back browser, dan Call Stack rekursi.")
            )
        )

        val floor2 = DungeonFloor(
            floorNumber = 2,
            title = "Pertemuan 2: Binary Search Tree",
            fileName = "ASD_Pertemuan2_Binary_Tree.pptx",
            materialType = MaterialType.PPTX,
            summary = "Memahami Binary Search Tree dan menelusuri Inorder Traversal baris-per-baris secara real-time.",
            loreConnection = "Nyambung dari Call Stack di Floor 1! Rekursi Inorder Traversal pada Binary Tree menggunakan Call Stack di belakang layar.",
            selectedTopicsCount = 3,
            modules = listOf(
                LearningModule(
                    title = "Modul 1: Inorder Traversal pada BST",
                    loreConnection = "Menggunakan mekanisme Call Stack (Floor 1) untuk menelusuri cabang kiri, cetak, lalu cabang kanan.",
                    explanation = "Binary Search Tree (BST) menyimpan nilai lebih kecil di cabang kiri dan nilai lebih besar di cabang kanan. Dengan Inorder Traversal (Kiri → Cetak → Kanan), seluruh data otomatis keluar dalam keadaan terurut menaik!",
                    analogy = "Seperti membaca kamus bercabang: selalu cek halaman paling kiri dulu sebelum membaca halaman tengah lalu kanan.",
                    keyTakeaways = listOf(
                        "Anak kiri selalu lebih kecil dari parent; anak kanan lebih besar.",
                        "Urutan Inorder: Kiri → Root → Kanan menghasilkan data terurut.",
                        "Pencarian pada BST seimbang berkecepatan O(log n)."
                    ),
                    visualAnimation = bstVisual,
                    codeWalkthrough = bstCodeWalkthrough,
                    miniGame = MiniGameData(
                        type = MiniGameType.SEQUENCE_BUILDER,
                        instruction = "Susun urutan langkah Inorder Traversal yang benar!",
                        sequenceSteps = listOf(
                            "Cek base case: jika node == null, langsung return",
                            "Panggil rekursi ke cabang kiri: inorder(node.left)",
                            "Cetak nilai node saat ini: print(node.value)",
                            "Panggil rekursi ke cabang kanan: inorder(node.right)"
                        )
                    )
                )
            ),
            miniBossQuestions = listOf(
                QuizQuestion(
                    question = "Traversal manakah pada Binary Search Tree yang menghasilkan output terurut dari kecil ke besar?",
                    options = listOf("Inorder Traversal", "Preorder Traversal", "Postorder Traversal", "Random Traversal"),
                    correctIndex = 0,
                    explanation = "Inorder (Kiri → Cetak → Kanan) selalu menghasilkan urutan menaik pada BST."
                ),
                QuizQuestion(
                    question = "Apa fungsi baris `if (node == null) return` pada fungsi rekursif Tree?",
                    options = listOf(
                        "Base case agar rekursi berhenti saat mencapai ujung daun",
                        "Menghapus seluruh isi Tree",
                        "Mengurutkan array secara acak",
                        "Memperbesar ukuran memori"
                    ),
                    correctIndex = 0,
                    explanation = "Tanpa base case, rekursi akan terus memanggil dirinya sendiri hingga terjadi StackOverflowError."
                )
            ),
            flashcards = listOf(
                Flashcard("Apa aturan utama Binary Search Tree?", "Sub-pohon kiri < nilai node < sub-pohon kanan."),
                Flashcard("Urutan langkah Inorder Traversal?", "Kunjungi Kiri → Cetak Node → Kunjungi Kanan.")
            )
        )

        return CourseDungeon(
            courseName = "Algoritma & Struktur Data",
            description = "Kuasai Stack, Queue, hingga Binary Search Tree dengan visualisasi real-time!",
            iconKey = "code",
            floors = listOf(floor1, floor2)
        )
    }

    fun demoJaringanDungeon(): CourseDungeon {
        val httpVisual = VisualAnimationData(
            type = VisualType.SCENE_2D,
            title = "Animasi 2D: Alur Request-Response HTTP",
            sceneKind = "CLIENT_SERVER",
            steps = listOf(
                VisualStep("1. Client Mengirim Request", "HP / Browser mengirim paket HTTP GET/POST meluncur menuju API Server.", "0"),
                VisualStep("2. Server Validasi & Query", "API Server memvalidasi token lalu meneruskan query SQL ke Database.", "1"),
                VisualStep("3. Database Mengembalikan Data", "Database menemukan data yang diminta dan mengirimkannya balik ke Server.", "2"),
                VisualStep("4. JSON 200 OK Tampil di Layar", "Server membungkus hasil menjadi JSON dan mengirimkannya kembali ke HP!", "3")
            )
        )

        val floor1 = DungeonFloor(
            floorNumber = 1,
            title = "Pertemuan 1: Arsitektur HTTP & REST API",
            fileName = "Jarkom_HTTP_REST_API.pptx",
            materialType = MaterialType.PPTX,
            summary = "Memahami cara kerja Client, API Server, Database, dan kode status HTTP.",
            loreConnection = "Pintu masuk memahami bagaimana aplikasi Android berkomunikasi dengan server dan AI di internet!",
            selectedTopicsCount = 2,
            modules = listOf(
                LearningModule(
                    title = "Modul 1: Siklus Request-Response HTTP",
                    loreConnection = "Dasar penting sebelum belajar keamanan API dan WebSocket di pertemuan berikutnya.",
                    explanation = "HTTP bekerja dengan pola Request-Response: Client mengirim permintaan (method GET, POST, PUT, DELETE), Server memproses logika & mengakses Database, lalu membalas dengan status code (seperti 200 OK atau 404 Not Found) beserta data JSON.",
                    analogy = "Seperti di restoran: Kamu (Client) memberi pesanan ke Pelayan (API Server), Koki (Database) menyiapkan makanan, lalu Pelayan mengantarkannya balik ke mejamu.",
                    keyTakeaways = listOf(
                        "GET untuk mengambil data, POST untuk mengirim/membuat data baru.",
                        "Status 2xx artinya sukses, 4xx kesalahan client, 5xx kesalahan server.",
                        "Format pertukaran data modern paling populer adalah JSON."
                    ),
                    visualAnimation = httpVisual,
                    miniGame = MiniGameData(
                        type = MiniGameType.MYTH_VS_FACT,
                        instruction = "Tangkal miskonsepsi! Tentukan FAKTA atau MITOS.",
                        mythStatements = listOf(
                            MythStatement("Kode status HTTP 200 artinya permintaan berhasil diproses oleh server.", true, "Tepat! 200 OK menandakan request sukses."),
                            MythStatement("Aplikasi mobile langsung mengakses Database tanpa lewat API Server demi keamanan.", false, "Mitos! Aplikasi harus lewat API Server agar kredensial database aman dan validasi terjaga."),
                            MythStatement("HTTP 404 berarti resource atau endpoint yang diminta tidak ditemukan.", true, "Benar! 404 Not Found menandakan alamat/data tidak ada.")
                        )
                    )
                )
            ),
            miniBossQuestions = listOf(
                QuizQuestion(
                    question = "Method HTTP manakah yang paling tepat untuk mengambil daftar materi kuliah dari server?",
                    options = listOf("GET", "DELETE", "DROP", "KILL"),
                    correctIndex = 0,
                    explanation = "GET digunakan untuk membaca/mengambil data tanpa mengubah state server."
                )
            ),
            flashcards = listOf(
                Flashcard("Apa arti HTTP Status 404?", "Not Found — alamat atau data yang diminta tidak ditemukan di server.")
            )
        )

        return CourseDungeon(
            courseName = "Jaringan & Arsitektur Web",
            description = "Pelajari alur HTTP, REST API, dan komunikasi Client-Server dengan animasi aliran data!",
            iconKey = "network",
            floors = listOf(floor1)
        )
    }
}
