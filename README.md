# 🐚 Java Shell | Codecrafters Challenge

A Unix-like command-line shell built in **Java** as part of the **Codecrafters Shell Challenge**. The project recreates the core functionality of a real shell by implementing features incrementally, providing hands-on experience with process management, command parsing, pipes, redirections, and built-in commands.

> **Status:** Completed major Codecrafters Shell milestones 🚀

---

## 📸 Demo

> Replace the image/link below with your own.

[🎥 Watch Demo](https://www.loom.com/share/0df28d0521504cac85128895d81e194e)

---

## ✨ Features

### Built-in Commands
- `echo`
- `pwd`
- `cd`
- `type`
- `exit`

### External Commands
- Execute system commands using Java's `ProcessBuilder`

### Command Parsing
- Tokenization
- Single quotes (`'`)
- Double quotes (`"`)
- Escape characters (`\`)

### I/O Redirection
- `>`
- `>>`
- `2>`
- `2>>`

### Pipelines
- Single and multi-stage pipelines (`|`)

### Background Jobs
- Run commands using `&`
- Job tracking

### Error Handling
- Invalid commands
- Missing files
- Invalid directories
- Process failures

---

## 🛠️ Tech Stack

- Java
- ProcessBuilder API
- Java NIO
- Java Collections Framework
- Object-Oriented Programming

---

## 📂 Project Structure

```
.
├── src/
│   ├── Main.java
│   ├── Shell.java
│   ├── Parser.java
│   ├── Builtins.java
│   ├── Pipeline.java
│   ├── Jobs.java
│   └── ...
├── codecrafters.yml
├── your_program.sh
└── README.md
```

---

## 🚀 Getting Started

### Clone the repository

```bash
git clone https://github.com/<your-username>/shell-java.git
cd shell-java
```

### Run the shell

```bash
./your_program.sh
```

Or execute the Java program directly depending on your setup.

---

## 💻 Example Usage

```bash
$ pwd
/home/vivek

$ echo Hello World
Hello World

$ type echo
echo is a shell builtin

$ ls

$ ls | grep java

$ cat input.txt > output.txt

$ sleep 10 &
```

---

## 🧠 Key Concepts Learned

- Building an interactive command-line application
- Process creation using `ProcessBuilder`
- Parsing shell commands
- Handling quoted strings and escape sequences
- Standard input/output/error redirection
- File operations using Java NIO
- Pipeline execution
- Background process management
- Writing modular and maintainable Java code

---

## 📈 Challenge Progress

- ✅ Interactive Prompt
- ✅ Execute External Commands
- ✅ Built-in Commands
- ✅ Command Parsing
- ✅ Quote Handling
- ✅ Escape Sequences
- ✅ Output Redirection
- ✅ Error Redirection
- ✅ Pipelines
- ✅ Background Jobs
- ✅ Job Management

---

## 🎯 About This Project

This project was developed while completing the **Codecrafters Shell Challenge**, where each feature is implemented incrementally through automated tests. The goal is to understand how real Unix shells work internally by building one from scratch.

---

## 🤝 Contributing

Contributions, suggestions, and improvements are always welcome.

1. Fork the repository
2. Create a feature branch
3. Commit your changes
4. Open a Pull Request

---

## 📜 License

This project is licensed under the MIT License.

---

## ⭐ If you found this project useful

Give it a ⭐ on GitHub!
