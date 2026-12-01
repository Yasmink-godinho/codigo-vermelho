package com.codigovermelho.atendimento.bdd;

import io.cucumber.spring.CucumberContextConfiguration;
import org.springframework.boot.test.context.SpringBootTest;

@CucumberContextConfiguration
@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:cucumber-atendimento;DB_CLOSE_DELAY=-1")
public class CucumberSpringConfiguration {
}
