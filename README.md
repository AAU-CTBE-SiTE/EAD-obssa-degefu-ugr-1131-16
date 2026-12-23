# Spring AI Lab

A hands-on laboratory exploring the capabilities of **Spring AI** through a Spring Boot application integrated with locally hosted Large Language Models (LLMs) using Ollama.

The project progresses from basic conversational AI to more advanced capabilities, including structured outputs, streaming responses, conversation memory, vector similarity retrieval, and database-grounded question answering through Java tool calling.

The primary goal is to understand how AI models can be integrated into traditional backend applications using reusable, maintainable Spring components.

---

## Table of Contents

- [Overview](#overview)
- [Implemented Features](#implemented-features)
- [Technology Stack](#technology-stack)
- [Architecture](#architecture)
- [Project Structure](#project-structure)
- [Getting Started](#getting-started)
- [Feature Demonstrations](#feature-demonstrations)
- [Database-Grounded AI Assistant](#database-grounded-ai-assistant)
- [Vector Similarity Retrieval](#vector-similarity-retrieval)

---

## Overview

Traditional backend applications retrieve information through predefined API endpoints and database queries. LLM-powered applications introduce an additional interaction layer, allowing users to communicate with systems using natural language.

This project investigates how Spring AI bridges these two approaches.

The application demonstrates how to:

- Communicate with locally hosted language models.
- Construct reusable and dynamic prompts.
- Convert AI-generated responses into Java objects.
- Stream generated responses incrementally.
- Maintain conversation history across multiple requests.
- Generate embeddings and perform similarity-based retrieval.
- Allow an LLM to invoke Java methods.
- Retrieve live database information to answer natural-language questions.

The project uses a university course management scenario to demonstrate how an AI assistant can interact with structured application data.

---

## Implemented Features

| Feature | Description |
|---|---|
| Basic Chat | Communicate with an LLM through a REST endpoint. |
| Prompt Engineering | Use system prompts, user prompts, and dynamic templates. |
| AI Configuration | Centralize reusable AI client configuration. |
| Structured Outputs | Convert model responses into typed Java objects. |
| Streaming | Deliver generated responses incrementally. |
| Conversation Memory | Maintain context across requests using conversation identifiers. |
| Embeddings | Convert text into numerical vector representations. |
| Vector Retrieval | Store and retrieve information using vector similarity. |
| Java Tool Calling | Allow the model to request execution of registered Java methods. |
| Database-Grounded QA | Answer questions using information retrieved from PostgreSQL. |

---

## Technology Stack

| Technology | Purpose |
|---|---|
| Java | Backend programming language |
| Spring Boot | Application framework |
| Spring AI | LLM integration and AI abstractions |
| Spring Web | REST API development |
| Spring Data JPA | Relational database access |
| PostgreSQL | Persistent relational data storage |
| pgvector | Vector storage and similarity retrieval |
| Ollama | Local LLM hosting and inference |
| Maven | Dependency and build management |
| Docker Compose | Local database infrastructure |
| Postman | API testing and demonstration |

---

## Architecture

The application combines conventional backend architecture with AI-specific components.

```mermaid
flowchart TD
    Client[Postman / API Client] --> Controller[REST Controllers]
    Controller --> ChatClient[Spring AI ChatClient]

    ChatClient <--> Ollama[Ollama Chat Model]
    ChatClient <--> Memory[Conversation Memory]
    ChatClient <--> Tools[Java Tools]

    Tools --> Repository[Spring Data JPA Repository]
    Repository --> DB[(PostgreSQL)]

    Controller --> Embedding[Embedding Model]
    Embedding <--> Ollama
    Controller --> VectorStore[Vector Store]
    VectorStore --> Embedding
    VectorStore --> VectorDB[(PostgreSQL + pgvector)]
```

### Main components

- **Controllers:** Expose AI capabilities through REST endpoints.
- **AI configuration:** Provides reusable AI client configuration.
- **DTOs:** Define structured response formats.
- **Conversation memory:** Maintains conversational context.
- **Vector store:** Supports similarity-based information retrieval.
- **Java tools:** Expose controlled application operations to the model.
- **Repositories:** Retrieve structured information from PostgreSQL.
- **Entities:** Represent persistent application data.

---

## Project Structure

```text
spring-ai-lab/
├── screenshots/
│   ├── chat_endpoint.png
│   ├── db-assistance_endpoint.png
│   ├── quiz_endpoint.png
│   ├── session_memory_chat_endpoint.png
│   ├── session_memory_chat_endpoint_2.png
│   ├── steam_endpoint.png
│   ├── tutor_endpoint.png
│   └── vectors_endpoint.png
│
├── src/
│   ├── main/
│   │   ├── java/com/ob22a/spring_ai/
│   │   │   ├── SpringAiApplication.java
│   │   │   ├── config/
│   │   │   │   ├── AIConfig.java
│   │   │   │   └── DataInitializer.java
│   │   │   ├── controller/
│   │   │   │   ├── ChatController.java
│   │   │   │   ├── DatabaseAssistantController.java
│   │   │   │   ├── EmbeddingController.java
│   │   │   │   ├── QuizController.java
│   │   │   │   └── VectorController.java
│   │   │   ├── dto/
│   │   │   │   └── Quiz.java
│   │   │   ├── entity/
│   │   │   │   └── Course.java
│   │   │   ├── repository/
│   │   │   │   └── CourseRepository.java
│   │   │   └── tools/
│   │   │       └── CourseTools.java
│   │   └── resources/
│   │       └── application.yml
│   └── test/
│       └── java/com/ob22a/spring_ai/
│           └── SpringAiApplicationTests.java
│
├── .mvn/
├── compose.yml
├── init.sql
├── pom.xml
├── mvnw
├── mvnw.cmd
├── HELP.md
└── README.md
```

Generated build directories and IDE-specific configuration are omitted.

---

## Getting Started

### Prerequisites

Install the following before running the application:

- Java Development Kit (JDK)
- Maven or the included Maven Wrapper
- Docker and Docker Compose
- Ollama
- Git
- Postman or another HTTP client

### 1. Clone the repository

```bash
git clone <repository-url>
cd <repository-directory>
```

### 2. Install and configure Ollama

Download Ollama from:

https://ollama.com/download

Verify the installation:

```bash
ollama --version
```

Check the models currently installed:

```bash
ollama list
```

Download the chat and embedding models specified in
`src/main/resources/application.yml`.

For example:

```bash
ollama pull qwen2.5:7b
ollama pull nomic-embed-text
```

These are example models. Ensure that the model names in
`application.yml` match the models installed locally.

The chat model should support tool calling if you intend to use
the database assistant.

Ollama normally exposes its local API at:

```text
http://localhost:11434
```

### 3. Start the database

From the project root:

```bash
docker compose up -d
```

Verify the containers:

```bash
docker compose ps
```

The project includes a Compose configuration and an SQL initialization
file for the database environment.

Review `compose.yml`, `init.sql`, and `application.yml` to ensure
that the database connection settings are consistent.

### 4. Configure the application

Application configuration is located in:

```text
src/main/resources/application.yml
```

Review the following settings:

- Ollama server URL.
- Chat model name.
- Embedding model name.
- PostgreSQL connection URL.
- Database credentials.
- Vector store configuration.
- Embedding dimensions.

The embedding dimensions configured for the vector store must match
the output dimensions of the selected embedding model.

### 5. Run the application

Using the Maven Wrapper on Windows:

```powershell
.\mvnw.cmd spring-boot:run
```

On Linux or macOS:

```bash
./mvnw spring-boot:run
```

Alternatively, open the project in IntelliJ IDEA and run
`SpringAiApplication.java`.

### 6. Test the API

Open Postman and send requests to the endpoints defined in the
controller classes.

The default Spring Boot port is `8080`, unless overridden in
`application.yml`.

---

## Feature Demonstrations

The following screenshots demonstrate the implemented features
through Postman.

### 1. Basic AI Chat

The application communicates with an LLM through Spring AI's
`ChatClient`.

A user submits a message, and the model generates a natural-language
response.

This establishes the foundation for the remaining AI features.

![Basic chat endpoint](screenshots/chat_endpoint.png)

### 2. System Prompts and Dynamic Prompt Templates

System prompts define the assistant's behavior, while dynamic
templates allow request-specific information to be inserted into
reusable prompts.

For example, a tutoring assistant can be instructed to explain a
topic according to a particular difficulty level.

This approach separates prompt structure from dynamic user input.

![Tutor endpoint](screenshots/tutor_endpoint.png)

### 3. Structured Outputs

Instead of returning only unstructured text, Spring AI can map
generated responses into Java types.

The project demonstrates this capability through quiz generation,
using the `Quiz` DTO and its nested question structure.

A structured response is easier for other backend components and
frontend applications to consume.

Illustrative response:

```json
{
  "topic": "Java",
  "questions": [
    {
      "question": "What is an interface in Java?",
      "options": [
        "A database",
        "A contract for behavior",
        "A loop",
        "A primitive type"
      ],
      "correctAnswer": "A contract for behavior"
    }
  ]
}
```

![Quiz endpoint](screenshots/quiz_endpoint.png)

### 4. Streaming Responses

Traditional synchronous generation returns the response after
generation has completed.

Streaming allows the application to receive generated content
incrementally, reducing the time before the user sees the first
part of the response.

This is particularly useful for conversational interfaces and
long-form generated content.

![Streaming endpoint](screenshots/steam_endpoint.png)

### 5. Conversation Memory

A standard model request does not automatically retain the context
of previous independent requests.

Conversation memory allows the application to maintain a history
of messages and provide relevant conversational context to the
model.

Conversation identifiers distinguish separate sessions.

For example:

```text
User: My favorite programming language is Java.

Assistant: Java is a popular language for backend development.

User: What is my favorite programming language?

Assistant: Your favorite programming language is Java.
```

The following screenshots demonstrate successive requests
within a conversation.

![Conversation memory first request](screenshots/session_memory_chat_endpoint.png)

![Conversation memory follow-up request](screenshots/session_memory_chat_endpoint_2.png)

### 6. Embeddings and Vector Similarity

Embeddings represent text as numerical vectors.

These vectors can be stored and compared to retrieve information
based on similarity rather than exact keyword matching.

For example:

```text
Stored text:
"Java supports object-oriented programming."

Search query:
"How does Java organize programs around objects?"
```

Although the wording differs, the two texts may be semantically
related.

The project demonstrates vector-based storage and retrieval as
an independent AI capability.

![Vector similarity endpoint](screenshots/vectors_endpoint.png)

### 7. Database-Grounded AI Assistant

The assistant can answer questions using current information
retrieved from a relational database.

Instead of relying exclusively on the model's training data,
Spring AI exposes Java methods that retrieve application data.

The model can request an appropriate tool, receive its result,
and use that result to formulate a natural-language answer.

![Database assistant endpoint](screenshots/db-assistance_endpoint.png)

---

## Database-Grounded AI Assistant

The database assistant is the final integration exercise of
the laboratory.

It combines:

- Spring AI tool calling.
- Java methods annotated with `@Tool`.
- Spring Data JPA repositories.
- PostgreSQL.
- Natural-language question answering.

### Example questions

- How many seats are available in Java?
- What courses are currently available?
- Which course has the fewest available seats?
- How many students are enrolled across all courses?
- What is the capacity of the Distributed Systems course?

### Execution flow

```mermaid
sequenceDiagram
    participant User
    participant API as Spring Boot API
    participant AI as LLM
    participant Tool as Java Tool
    participant DB as PostgreSQL

    User->>API: How many seats are available in Java?
    API->>AI: Question + available tool definitions
    AI-->>API: Request getCourseDetails("Java")
    API->>Tool: Invoke Java method
    Tool->>DB: Retrieve course information
    DB-->>Tool: Course record
    Tool-->>API: Course details
    API->>AI: Tool result
    AI-->>API: Java has 15 available seats.
    API-->>User: Natural-language response
```

### Example tool concept

A Java method can be exposed to the model using the
`@Tool` annotation.

```java
@Tool(description = """
        Retrieve course information by course name.
        Includes capacity and available seats.
        """)
public String getCourseDetails(String name) {
    return repository.findByNameIgnoreCase(name)
            .map(course -> """
                    Course: %s
                    Capacity: %d
                    Available seats: %d
                    """.formatted(
                    course.getName(),
                    course.getCapacity(),
                    course.getAvailableSeats()))
            .orElse("Course not found.");
}
```

The model receives a description of the tool and its parameters.

When the model requests the operation, Spring AI handles the
tool invocation and provides the result back to the model.

### Why use tools instead of generating SQL directly?

Java tools provide a controlled interface between the model
and the application's database.

Benefits include:

- Explicitly defined operations.
- Reusable business logic.
- Controlled database access.
- Parameter validation.
- Separation of AI and persistence logic.
- Reduced dependence on model-generated SQL.
- Access to current application data.

The model does not need direct database credentials or
unrestricted SQL execution privileges.

### Example interaction

```text
User:
How many seats are available in Java?

Tool invocation:
getCourseDetails("Java")

Database result:
Capacity: 50
Enrolled students: 35
Available seats: 15

Assistant:
The Java course currently has 15 available seats.
```

The numerical values above are illustrative.

### Structured data grounding

This implementation demonstrates retrieval-augmented
question answering over structured application data.

Unlike conventional document-based RAG, it retrieves
information through Java tools and relational database queries
rather than embedding and retrieving document chunks.

This makes the approach particularly suitable for live
business information such as:

- Course enrollment.
- Product inventory.
- Order status.
- Restaurant availability.
- Sales totals.
- Delivery tracking.

---

## Vector Similarity Retrieval

The project also explores vector-based retrieval independently
of the database assistant.

The general process is:

1. Receive text.
2. Generate an embedding using an embedding model.
3. Store the vector and associated information.
4. Generate an embedding for a search query.
5. Compare the query vector with stored vectors.
6. Return similar results.

### Vector retrieval vs. database tool calling

| Property | Vector Retrieval | Database Tool Calling |
|---|---|---|
| Retrieval mechanism | Semantic similarity | Java methods and database queries |
| Embeddings | Required | Not required |
| Typical data | Text and unstructured content | Structured application records |
| Best suited for | Semantic search | Live business information |
| Aggregations | Not its primary purpose | Supported through Java or SQL |
| Data freshness | Depends on index updates | Retrieved from the database |

These capabilities can eventually be combined into a
hybrid AI assistant.