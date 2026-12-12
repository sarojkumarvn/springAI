package com.viper.learn_spring_ai.service;


import com.viper.learn_spring_ai.dto.Joke;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.SimpleLoggerAdvisor;
import org.springframework.ai.chat.prompt.PromptTemplate;
import org.springframework.ai.document.Document;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.stereotype.Service;


import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@Slf4j
@RequiredArgsConstructor
public class AIService {

    public final ChatClient chatClient ;
    private final EmbeddingModel embeddingModel ;
    private final VectorStore vectorStore ;


    public float[] getEmbeddings(String text) {
        return embeddingModel.embed(text) ;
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
                        .filterExpression("topic == 'ai' or topic == 'vectorstore'" )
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



    public void ingestDataToVectorStore() {
        List<Document> movies = List.of(
                new Document("A thief who steals corporate secrets through the use of dream-sharing technology.",
                        Map.of("title", "Inception", "genre", "Sci-Fi", "year", 2010)),

                new Document("A team of explorers travel through a wormhole in space in an attempt to ensure humanity's survival.",
                        Map.of("title", "Interstellar", "genre", "Sci-Fi", "year", 2014)),

                new Document("A poor yet passionate young man falls in love with a rich young woman, giving her a sense of freedom.",
                        Map.of("title", "The Notebook", "genre", "Romance", "year", 2004))
        );

        vectorStore.add(movies);
        vectorStore.add(springAiDocs()) ;
    }

    public List<Document> similaritySearch(String text) {
        return vectorStore.similaritySearch(SearchRequest.builder()
                        .query(text)
                        .topK(3)
                        .similarityThreshold(0.3)
                .build()) ;



    }


    public String getJoke(String topic) {
        String systemPrompt= """
                You are a sarcastic joker , you make poetic jokes in 4 lines 
                you dont make jokes about politics .
                Give a joke on the topic : {topic}
                """ ;

        PromptTemplate promptTemplate = new PromptTemplate(systemPrompt) ;
        String renderedText = promptTemplate.render(Map.of("topic" ,topic)) ;



        var response = chatClient.prompt()
                .user(renderedText)
                .advisors(
                        new SimpleLoggerAdvisor()
                )
                .call()
                .entity(Joke.class);

        return response.text() ;
    }
}
