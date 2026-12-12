package com.viper.learn_spring_ai.service;


import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
public class AIServiceTest {

    @Autowired
    private AIService aiService ;






    @Test
    public void testGetJokes() {
        var joke = aiService.getJoke("Programmers") ;
        System.out.println(joke);
    }


    @Test
    public void testEmbedText() {
        var embed = aiService.getEmbeddings("Hurrah");

        System.out.println(embed.length);

    }

    @Test
    public void testdataToVectorStore() {
        aiService.ingestDataToVectorStore();

    }

    @Test
    public void testSimilaritySearch() {
       var res = aiService.similaritySearch("space movie");
        System.out.println(res);

    }
}
