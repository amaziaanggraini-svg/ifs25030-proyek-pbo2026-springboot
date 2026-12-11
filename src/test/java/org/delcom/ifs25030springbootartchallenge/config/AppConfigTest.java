package org.delcom.ifs25030springbootartchallenge.config;

import org.delcom.ifs25030springbootartchallenge.adapter.ai.FallbackPromptGenerator;
import org.delcom.ifs25030springbootartchallenge.adapter.ai.RuleBasedPromptGenerator;
import org.delcom.ifs25030springbootartchallenge.domain.generation.IPromptGenerator;
import org.delcom.ifs25030springbootartchallenge.domain.repository.IUserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
class AppConfigTest {

    @Autowired
    private IPromptGenerator generator;

    @Autowired
    private IUserRepository users;

    @Test
    void noAiKeyUsesTemplateGenerator() {
        assertInstanceOf(RuleBasedPromptGenerator.class, generator);
    }

    @Test
    void rootAdminIsSeeded() {
        assertTrue(users.findByUsername("admin").isPresent());
    }

    @Test
    void generatorSelection() {
        AppConfig config = new AppConfig();
        assertInstanceOf(RuleBasedPromptGenerator.class, config.promptGenerator("", "k", "m", 5));
        assertInstanceOf(RuleBasedPromptGenerator.class, config.promptGenerator("http://x", "", "m", 5));
        assertInstanceOf(FallbackPromptGenerator.class, config.promptGenerator("http://x", "k", "", 5));
        assertInstanceOf(FallbackPromptGenerator.class, config.promptGenerator("http://x", "k", "m", 5));
        assertNotNull(config.clock());
        assertFalse(config.aiStatus("", "k", "m").enabled());
        assertFalse(config.aiStatus("http://x", "", "m").enabled());
        assertTrue(config.aiStatus("http://x", "k", "m").enabled());
        assertEquals("m", config.aiStatus("http://x", "k", " m ").model());
        assertEquals("gpt-4o-mini", config.aiStatus("http://x", "k", "").model());
        assertEquals("", config.aiStatus("", "", "").model());
        assertEquals("gpt-4o-mini", AppConfig.modelOrDefault(null));
    }
}
