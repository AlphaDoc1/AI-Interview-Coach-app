package com.example.aiinterviewcoach.data

/**
 * Hardcoded fallback questions used when both Supabase and Gemini fail.
 * 5+ questions per round type to ensure the app remains functional offline.
 */
object FallbackQuestions {

    data class AptitudeQ(
        val question_text: String,
        val options: List<String>,
        val correct_answer: String,
        val difficulty: String,
        val hints: String
    )

    data class CodingQ(
        val question_text: String,
        val difficulty: String,
        val hints: String,
        val expected_answer: String,
        val test_cases: List<Pair<String, String>>
    )

    val aptitudeQuestions = listOf(
        AptitudeQ(
            question_text = "What is the time complexity of binary search?",
            options = listOf("O(n)", "O(log n)", "O(n log n)", "O(1)"),
            correct_answer = "O(log n)",
            difficulty = "easy",
            hints = "Think about how the search space reduces at each step."
        ),
        AptitudeQ(
            question_text = "Which data structure uses LIFO principle?",
            options = listOf("Queue", "Stack", "Array", "Linked List"),
            correct_answer = "Stack",
            difficulty = "easy",
            hints = "Think about stacking plates on top of each other."
        ),
        AptitudeQ(
            question_text = "A train travels 360 km in 6 hours. What is its speed in m/s?",
            options = listOf("16.67 m/s", "60 m/s", "100 m/s", "36 m/s"),
            correct_answer = "16.67 m/s",
            difficulty = "medium",
            hints = "Convert km/hr to m/s by multiplying by 5/18."
        ),
        AptitudeQ(
            question_text = "What is the next number in the sequence: 2, 6, 12, 20, 30, ?",
            options = listOf("40", "42", "36", "48"),
            correct_answer = "42",
            difficulty = "medium",
            hints = "Look at the differences between consecutive terms."
        ),
        AptitudeQ(
            question_text = "If all Bloops are Razzles and all Razzles are Lazzles, then all Bloops are definitely Lazzles?",
            options = listOf("True", "False", "Cannot be determined", "Sometimes true"),
            correct_answer = "True",
            difficulty = "easy",
            hints = "Think about transitive relationships in set theory."
        ),
        AptitudeQ(
            question_text = "What is the worst-case time complexity of quicksort?",
            options = listOf("O(n log n)", "O(n)", "O(n²)", "O(log n)"),
            correct_answer = "O(n²)",
            difficulty = "medium",
            hints = "Consider what happens when the pivot is always the smallest or largest element."
        ),
        AptitudeQ(
            question_text = "In a min-heap, where is the minimum element located?",
            options = listOf("Last node", "Root node", "Any leaf node", "Middle node"),
            correct_answer = "Root node",
            difficulty = "easy",
            hints = "Think about the heap property."
        )
    )

    val codingQuestions = listOf(
        CodingQ(
            question_text = "Two Sum: Given an array of integers nums and an integer target, return indices of the two numbers such that they add up to target. You may assume each input has exactly one solution, and you may not use the same element twice.",
            difficulty = "easy",
            hints = "Use a hash map to store complements as you iterate.",
            expected_answer = "Use a HashMap to store number->index mappings. For each element, check if (target - current) exists in the map.",
            test_cases = listOf(
                Pair("[2,7,11,15], target=9", "[0,1]"),
                Pair("[3,2,4], target=6", "[1,2]"),
                Pair("[3,3], target=6", "[0,1]"),
                Pair("[1,2,3,4,5], target=9", "[3,4]"),
                Pair("[-1,-2,-3,-4,-5], target=-8", "[2,4]"),
                Pair("[0,4,3,0], target=0", "[0,3]"),
                Pair("[1,5,8,3,9,2], target=7", "[2,5]"),
                Pair("[100,200,300,400], target=700", "[2,3]"),
                Pair("[1], target=1", "No solution"),
                Pair("[5,5,5], target=10", "[0,1]")
            )
        ),
        CodingQ(
            question_text = "Reverse a Linked List: Given the head of a singly linked list, reverse the list and return the reversed list.",
            difficulty = "easy",
            hints = "Use three pointers: previous, current, and next.",
            expected_answer = "Iteratively reverse pointers. Initialize prev=null, curr=head. While curr!=null: store next, point curr.next to prev, move prev and curr forward.",
            test_cases = listOf(
                Pair("[1,2,3,4,5]", "[5,4,3,2,1]"),
                Pair("[1,2]", "[2,1]"),
                Pair("[1]", "[1]"),
                Pair("[]", "[]"),
                Pair("[1,2,3]", "[3,2,1]"),
                Pair("[10,20,30,40]", "[40,30,20,10]"),
                Pair("[5]", "[5]"),
                Pair("[1,1,1]", "[1,1,1]"),
                Pair("[1,2,3,4,5,6,7,8,9,10]", "[10,9,8,7,6,5,4,3,2,1]"),
                Pair("[100,200]", "[200,100]")
            )
        ),
        CodingQ(
            question_text = "Valid Parentheses: Given a string s containing just the characters '(', ')', '{', '}', '[' and ']', determine if the input string is valid. An input string is valid if open brackets are closed by the same type of brackets and in the correct order.",
            difficulty = "easy",
            hints = "Use a stack. Push opening brackets, pop and compare for closing brackets.",
            expected_answer = "Use a stack. For each char: if opening bracket, push. If closing bracket, check if stack is empty or top doesn't match -> invalid. At end, stack must be empty.",
            test_cases = listOf(
                Pair("()", "true"),
                Pair("()[]{}", "true"),
                Pair("(]", "false"),
                Pair("([)]", "false"),
                Pair("{[]}", "true"),
                Pair("", "true"),
                Pair("(", "false"),
                Pair("((()))", "true"),
                Pair("[{()}]", "true"),
                Pair("}{", "false")
            )
        ),
        CodingQ(
            question_text = "FizzBuzz: Write a program that prints numbers from 1 to n. For multiples of 3, print 'Fizz'. For multiples of 5, print 'Buzz'. For multiples of both, print 'FizzBuzz'.",
            difficulty = "easy",
            hints = "Check divisibility by 15 first (both 3 and 5), then by 3, then by 5.",
            expected_answer = "Loop from 1 to n. Check if divisible by 15 first (FizzBuzz), then 3 (Fizz), then 5 (Buzz), else print number.",
            test_cases = listOf(
                Pair("n=1", "1"),
                Pair("n=3", "1,2,Fizz"),
                Pair("n=5", "1,2,Fizz,4,Buzz"),
                Pair("n=15", "1,2,Fizz,4,Buzz,Fizz,7,8,Fizz,Buzz,11,Fizz,13,14,FizzBuzz"),
                Pair("n=0", ""),
                Pair("n=6", "1,2,Fizz,4,Buzz,Fizz"),
                Pair("n=10", "1,2,Fizz,4,Buzz,Fizz,7,8,Fizz,Buzz"),
                Pair("n=30", "...FizzBuzz at 15 and 30"),
                Pair("n=2", "1,2"),
                Pair("n=20", "1,2,Fizz,4,Buzz,...,Buzz")
            )
        ),
        CodingQ(
            question_text = "Maximum Subarray: Given an integer array nums, find the subarray with the largest sum, and return its sum.",
            difficulty = "medium",
            hints = "Kadane's algorithm: track current sum and max sum.",
            expected_answer = "Use Kadane's algorithm. Initialize maxSum = nums[0], currentSum = nums[0]. For each element from index 1: currentSum = max(num, currentSum + num), maxSum = max(maxSum, currentSum).",
            test_cases = listOf(
                Pair("[-2,1,-3,4,-1,2,1,-5,4]", "6"),
                Pair("[1]", "1"),
                Pair("[5,4,-1,7,8]", "23"),
                Pair("[-1]", "-1"),
                Pair("[-2,-1]", "-1"),
                Pair("[1,2,3,4,5]", "15"),
                Pair("[-1,-2,-3,-4]", "-1"),
                Pair("[0,0,0,0]", "0"),
                Pair("[3,-2,5,-1]", "6"),
                Pair("[-2,1]", "1")
            )
        )
    )
}
