# CMPE 202 — Log Parser Application

## How to Run

```bash
# 1. Compile
mkdir -p out/main
find src/main -name "*.java" > sources.txt
javac -d out/main @sources.txt

# 2. Run
java -cp out/main com.logparser.Main --file input.txt

# Outputs: apm.json  application.json  request.json
```

## How to Run Tests

```bash
mkdir -p out/test
javac -cp out/main -d out/test src/test/java/com/logparser/TestRunner.java
java -cp out/main:out/test com.logparser.TestRunner
```

## Design Patterns
- **Strategy** — LogClassifier and LogAggregator interfaces with interchangeable implementations
- **Facade** — LogParserService hides pipeline complexity
- **Chain of Responsibility** — ClassificationRouter tries each classifier in order

## Output Files
| File | Contents |
|---|---|
| `apm.json` | min / median / average / max per metric |
| `application.json` | count per severity level |
| `request.json` | response times + status buckets per route |

## Part I
See `docs/design_document.pdf` for the full design writeup and class diagram.
