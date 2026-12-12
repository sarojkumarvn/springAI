package com.viper.learn_spring_ai.service;

import com.google.auto.value.AutoAnnotation;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;


@SpringBootTest
public class RAGServiceTest {

    @Autowired
    private RAGService ragService ;


    @Test
    public void testaskAi() {
        var response = ragService.askAi("what is meta data in document") ;
        System.out.println(response) ;
    }


    @Test
    public void ingestPdfToVectorStore() {
      ragService.ingestPdfToVectorStore();

    }


    @Test
    public void testaskAiWithAdvisors() {
        String res = ragService.askAiWithAdvisors("What are your opinion on politics" , "saroj123");
        System.out.println(res);

    }
}
