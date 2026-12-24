# Spring AI Lab

A hands-on laboratory exploring Spring AI through a Spring Boot application integrated with locally hosted language models using Ollama.

> **Note on the lab scope:** I initially understood the lab as an opportunity to independently experiment with Spring AI and implement its capabilities. As a result, I unintentionally went beyond the required scope, exploring features such as conversation memory, structured outputs, vector retrieval, and database-grounded question answering. All five mandatory tasks are implemented, and the additional features have been retained for learning purposes.

---

## Table of Contents

- [Core Spring AI Concepts](#core-spring-ai-concepts)
- [Implemented Features](#implemented-features)
- [Technology Stack](#technology-stack)
- [Architecture](#architecture)
- [Project Structure](#project-structure)
- [Getting Started](#getting-started)
- [Postman Demonstrations](#postman-demonstrations)
- [Database-Grounded AI Assistant](#database-grounded-ai-assistant)
- [References](#references)

---

## Core Spring AI Concepts

### ChatModel

`ChatModel` is Spring AI's abstraction for interacting with conversational language models. It allows the application to communicate with a model without depending directly on provider-specific HTTP requests.

### OllamaChatModel

`OllamaChatModel` is the Ollama-specific implementation of `ChatModel`. It communicates with the Ollama server to submit prompts and retrieve generated responses.

### ChatClient

`ChatClient` provides a fluent, higher-level API for interacting with language models.

```java
String response = chatClient.prompt()
        .system("You are a helpful university tutor.")
        .user("Explain polymorphism in Java.")
        .call()
        .content();
```

It also supports prompt templates, streaming, structured outputs, conversation memory, and tool calling.

### Spring Boot Auto-Configuration

Spring Boot automatically configures compatible components based on the dependencies and application properties.

With the Spring AI Ollama starter, Spring Boot can configure the Ollama model and provide the `ChatClient.Builder` for dependency injection.

Example configuration:

```yaml
spring:
  ai:
    ollama:
      base-url: http://localhost:11434
      chat:
        options:
          model: qwen2.5:7b
```

### Constructor Injection

Constructor injection allows Spring to provide the dependencies required by a class.

For example, a service can receive a configured `ChatClient` through its constructor:

```java
@Service
public class ChatService {

    private final ChatClient chatClient;

    public ChatService(ChatClient chatClient) {
        this.chatClient = chatClient;
    }

    public String chat(String message) {
        return chatClient.prompt()
                .user(message)
                .call()
                .content();
    }
}
```

The project centralizes AI client configuration in `AIConfig.java`, allowing the configured client to be reused across application components.

---

## Implemented Features

| Feature | Description | Scope |
|---|---|---|
| Ollama Integration | Run and communicate with locally hosted models. | Required |
| AI Configuration | Configure and inject reusable AI clients. | Required |
| Basic Chat | Expose AI-generated responses through REST. | Required |
| Postman Testing | Test and demonstrate AI endpoints. | Required |
| Prompt Engineering | Use system prompts and dynamic templates. | Additional |
| Structured Outputs | Map model responses to Java DTOs. | Additional |
| Streaming | Receive generated responses incrementally. | Additional |
| Conversation Memory | Maintain context across conversation sessions. | Additional |
| Embeddings | Generate numerical representations of text. | Additional |
| Vector Retrieval | Retrieve information through vector similarity. | Additional |
| Java Tool Calling | Allow the model to request registered Java operations. | Additional |
| Database-Grounded QA | Answer questions using information retrieved from PostgreSQL. | Additional |

---

## Technology Stack

| Technology | Purpose |
|---|---|
| Java | Backend programming language |
| Spring Boot | Application framework |
| Spring AI | AI integration |
| Spring Web | REST API development |
| Spring Data JPA | Database access |
| Ollama | Local model hosting and inference |
| PostgreSQL | Relational data storage |
| pgvector | Vector storage and similarity search |
| Maven | Dependency and build management |
| Docker Compose | Local database infrastructure |
| Postman | API testing |

---

## Architecture

```mermaid
flowchart TD
    Client[Postman] --> Controller[REST Controllers]
    Controller --> ChatClient[ChatClient]
    ChatClient --> Model[OllamaChatModel]
    Model <--> Ollama[Ollama Server]
    ChatClient <--> Memory[Conversation Memory]
    ChatClient <--> Tools[Java Tools]
    Tools --> Repository[JPA Repository]
    Repository --> DB[(PostgreSQL)]
    Controller --> VectorStore[Vector Store]
    VectorStore --> VectorDB[(PostgreSQL + pgvector)]
    VectorStore --> Embedding[Embedding Model]
    Embedding <--> Ollama
```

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
├── .mvn/
├── compose.yml
├── init.sql
├── pom.xml
├── mvnw
├── mvnw.cmd
└── README.md
```

---

## Getting Started

### Prerequisites

- Java JDK compatible with the project.
- Maven or the included Maven Wrapper.
- [Ollama](https://ollama.com/download).
- Docker and Docker Compose.
- Postman.

### 1. Clone the repository

```bash
git clone <repository-url>
cd <repository-directory>
```

### 2. Install and test Ollama independently

Verify the installation:

```bash
ollama --version
ollama list
```

Download the models configured in `application.yml`.

Example:

```bash
ollama pull qwen2.5:7b
ollama pull nomic-embed-text
```

Run the chat model independently of Spring Boot:

```bash
ollama run qwen2.5:7b
```

Enter a prompt directly in the terminal:

```text
Explain dependency injection in Spring Boot.
```

A successful generated response confirms that the model is functioning independently of Spring.

Ollama's default API address is:

```text
http://localhost:11434
```

Use the actual model names configured in the project.

### 3. Verify the Spring AI dependency

The project uses the Spring AI Ollama starter:

```xml
<dependency>
    <groupId>org.springframework.ai</groupId>
    <artifactId>spring-ai-starter-model-ollama</artifactId>
</dependency>
```

### 4. Start PostgreSQL

From the project root:

```bash
docker compose up -d
docker compose ps
```

The database infrastructure is defined in `compose.yml`, with initialization SQL provided in `init.sql`.

### 5. Configure the application

Review:

`src/main/resources/application.yml`

Ensure that the following settings match your local environment:

- Ollama server URL.
- Chat and embedding model names.
- PostgreSQL connection URL and credentials.
- Vector store configuration.
- Embedding dimensions.

### 6. Run the application

Windows:

```powershell
.\mvnw.cmd spring-boot:run
```

Linux or macOS:

```bash
./mvnw spring-boot:run
```

Alternatively, run `SpringAiApplication.java` from IntelliJ IDEA.

### 7. Test with Postman

Send requests to the endpoints defined in the controller classes.

The application normally runs on port `8080`, unless configured otherwise.

---

## Postman Demonstrations

The following screenshots demonstrate the implemented endpoints and their responses.

### 1. Basic AI Chat — Required

Communicates with the locally hosted model through a REST endpoint using `ChatClient`.

![Basic AI Chat Postman Test](screenshots/chat_endpoint.png)

### 2. Prompt Engineering

Demonstrates a tutoring assistant using system prompts and dynamic prompt templates.

![Tutor Endpoint Postman Test](screenshots/tutor_endpoint.png)

### 3. Structured Outputs

Generates a quiz and maps the model's response into a Java DTO.

![Quiz Endpoint Postman Test](screenshots/quiz_endpoint.png)

### 4. Streaming Responses

Receives generated content incrementally rather than waiting for the entire response.

![Streaming Endpoint Postman Test](screenshots/steam_endpoint.png)

### 5. Conversation Memory

Demonstrates how conversation identifiers allow the assistant to maintain context across successive requests.

**Initial request:**

![Conversation Memory Initial Request](screenshots/session_memory_chat_endpoint.png)

**Follow-up request:**

![Conversation Memory Follow-up Request](screenshots/session_memory_chat_endpoint_2.png)

### 6. Embeddings and Vector Similarity

Demonstrates text embedding, vector storage, and similarity-based retrieval.

![Vector Endpoint Postman Test](screenshots/vectors_endpoint.png)

### 7. Database-Grounded AI Assistant

Demonstrates natural-language question answering using information retrieved from PostgreSQL through Java tools.

![Database Assistant Postman Test](screenshots/db-assistance_endpoint.png)

---

## Database-Grounded AI Assistant

The assistant uses a university course management scenario to demonstrate how an LLM can retrieve current application data through registered Java tools.

### Example questions

- How many seats are available in Java?
- Which courses have available seats?
- What is the capacity of the Distributed Systems course?

### Execution flow

```mermaid
sequenceDiagram
    participant User
    participant API as Spring Boot
    participant AI as Ollama Model
    participant Tool as Java Tool
    participant DB as PostgreSQL

    User->>API: How many seats are available in Java?
    API->>AI: Question and tool definitions
    AI-->>API: Request course lookup
    API->>Tool: Invoke registered method
    Tool->>DB: Retrieve course information
    DB-->>Tool: Course record
    Tool-->>API: Course details
    API->>AI: Tool result
    AI-->>API: Generated answer
    API-->>User: Java has 15 available seats.
```

The implementation uses:

- `@Tool`-annotated Java methods.
- Spring Data JPA repositories.
- PostgreSQL.
- Spring AI tool calling.

This approach grounds responses in structured application data without requiring the model to generate and execute unrestricted SQL.

---

## Vector Similarity Retrieval

The project independently explores semantic retrieval using embeddings and pgvector.

The process consists of:

1. Generating embeddings from text.
2. Storing vectors and associated information.
3. Generating an embedding for a search query.
4. Retrieving similar stored vectors.

The vector retrieval feature and database assistant are separate implementations. They demonstrate two different retrieval approaches that could later be combined into a hybrid assistant.

| Vector Retrieval | Database Tool Calling |
|---|---|
| Semantic similarity | Structured database queries |
| Requires embeddings | Does not require embeddings |
| Suitable for unstructured text | Suitable for live business data |
| Uses a vector store | Uses Java methods and repositories |

---

## References

- [Spring AI Documentation](https://docs.spring.io/spring-ai/reference/)
- [Spring AI Chat Model](https://docs.spring.io/spring-ai/reference/api/chatmodel.html)
- [Spring AI ChatClient](https://docs.spring.io/spring-ai/reference/api/chatclient.html)
- [Spring AI Ollama](https://docs.spring.io/spring-ai/reference/api/chat/ollama-chat.html)
- [Spring AI Tool Calling](https://docs.spring.io/spring-ai/reference/api/tools.html)
- [Spring AI Vector Databases](https://docs.spring.io/spring-ai/reference/api/vectordbs.html)
- [Spring Boot Auto-Configuration](https://docs.spring.io/spring-boot/reference/using/auto-configuration.html)
- [Ollama Documentation](https://docs.ollama.com/)
- [pgvector](https://github.com/pgvector/pgvector)