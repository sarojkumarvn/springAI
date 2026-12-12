package com.viper.learn_spring_ai.service;

import com.viper.learn_spring_ai.advisors.TokenUsageAdvisor;
import lombok.RequiredArgsConstructor;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.SafeGuardAdvisor;
import org.springframework.ai.chat.client.advisor.api.MemoryAdvisor;
import org.springframework.ai.chat.client.advisor.vectorstore.VectorStoreChatMemoryAdvisor;
import org.springframework.ai.chat.prompt.PromptTemplate;
import org.springframework.ai.document.Document;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.ai.reader.pdf.PagePdfDocumentReader;
import org.springframework.ai.session.EventFilter;
import org.springframework.ai.session.SessionService;
import org.springframework.ai.session.advisor.SessionAdvisors;
import org.springframework.ai.transformer.splitter.TokenTextSplitter;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;



@Service
@RequiredArgsConstructor
public class RAGService {

    private final ChatClient chatClient ;
    private final EmbeddingModel embeddingModel ;
    private final VectorStore vectorStore ;
    private final SessionService sessionService ;

    @Value("classpath:docs/test-file.pdf")
    Resource pdfFile ;

    public String askAiWithAdvisors(String prompt, String userId) {
        return chatClient.prompt()
                .system("""
                You are an AI assistant named Cody.
                Greet users with your name, and with the user's name if you know it.
                Answer in a friendly, conversational tone.
                """)
                .user(prompt)
                .advisors(
                        new SafeGuardAdvisor(List.of("politics" , "gaming"))
                )
                // short-term memory: last 10 events of this user's session
                .advisors(SessionAdvisors.builder(sessionService)
                        .memory(memory -> memory.eventFilter(EventFilter.lastN(10)))
                        .build())
                .advisors(SessionAdvisors.session(userId))
                // long-term memory
                .advisors(VectorStoreChatMemoryAdvisor.builder(vectorStore)
                        .defaultTopK(4)
                        .build())
                .advisors(a -> a.param(MemoryAdvisor.CONVERSATION_ID, userId))
                .advisors(
                        new TokenUsageAdvisor()
                )
                .call()
                .content();
    }



    public String askAi(String prompt) {
        String template = """
        You are a friendly AI assistant helping a developer learn Spring AI.

        Rules:
        - Answer ONLY using the information in the Context section below.
        - If the context does not contain the answer, say "I don't have enough information to answer that" instead of guessing.
        - Do not make up class names, methods, properties, or version numbers.
        - Keep answers short and clear, ideally 2 to 4 sentences.
        - Use a code snippet only if the context contains one or the user asks for it.
        - Do not mention the words "context" or "documents" in your answer; respond naturally.
        - If the question is unclear, ask one short clarifying question.

        Context:
        {context}

        Answer in a friendly and conversational manner:
        """;

        List<Document> documents = vectorStore.similaritySearch(SearchRequest.builder()
                .query(prompt)
                .topK(2)
                .similarityThreshold(0.4)
                .filterExpression("file_name == 'test-file.pdf'" )
                .build()) ;

        String context = documents.stream()
                .map(Document::getText)
                .collect(Collectors.joining("\n\n"));

        PromptTemplate promptTemplate = new PromptTemplate(template) ;
        String systemPrompt = promptTemplate.render(Map.of("context" , context)) ;

        return chatClient.prompt()
                .system(systemPrompt)
                .user(prompt)
                .call()
                .content() ;

    }

    public void ingestPdfToVectorStore() {
        PagePdfDocumentReader reader = new PagePdfDocumentReader(pdfFile) ;
        List<Document> pages = reader.get() ;

        TokenTextSplitter tokenTextSplitter = TokenTextSplitter.builder()
                .withChunkSize(200)
                .build() ;
        List<Document> chunks = tokenTextSplitter.apply(pages) ;
        vectorStore.add(chunks) ;
    }

    public static List<Document> springAiDocs() {
        return List.of(
                new Document(
                        "Spring AI provides abstractions like ChatClient, ChatModel, and EmbeddingModel to interact with LLMs.",
                        Map.of("topic", "ai")
                ),
                new Document(
                        "A VectorStore is used to persist embeddings and perform similarity search for retrieval augmented generation.",
                        Map.of("topic", "vectorstore")
                ),
                new Document(
                        "Retrieval Augmented Generation combines vector similarity search with prompt augmentation to reduce hallucinations.",
                        Map.of("topic", "vectorstore")
                ),
                new Document(
                        "PgVectorStore stores embeddings inside PostgreSQL using the pgvector extension.",
                        Map.of("topic", "vectorstore")
                ),
                new Document(
                        "ChatClient provides a fluent API to send prompts to language models like OpenAI or Ollama.",
                        Map.of("topic", "ai")
                )
        );


    }
}
