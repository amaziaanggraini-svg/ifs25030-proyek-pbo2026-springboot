package org.delcom.ifs25030springbootartchallenge.config;

import org.delcom.ifs25030springbootartchallenge.adapter.ai.AiStatus;
import org.delcom.ifs25030springbootartchallenge.adapter.ai.FallbackPromptGenerator;
import org.delcom.ifs25030springbootartchallenge.adapter.ai.HttpLlmClient;
import org.delcom.ifs25030springbootartchallenge.adapter.ai.LlmClient;
import org.delcom.ifs25030springbootartchallenge.adapter.ai.LlmPromptGenerator;
import org.delcom.ifs25030springbootartchallenge.adapter.ai.RuleBasedPromptGenerator;
import org.delcom.ifs25030springbootartchallenge.adapter.presenter.ChallengePresenter;
import org.delcom.ifs25030springbootartchallenge.adapter.repository.JdbcChallengeRepository;
import org.delcom.ifs25030springbootartchallenge.adapter.repository.JdbcPromptRepository;
import org.delcom.ifs25030springbootartchallenge.adapter.repository.JdbcUserRepository;
import org.delcom.ifs25030springbootartchallenge.adapter.repository.SchemaInitializer;
import org.delcom.ifs25030springbootartchallenge.adapter.storage.FileStorage;
import org.delcom.ifs25030springbootartchallenge.domain.generation.IPromptGenerator;
import org.delcom.ifs25030springbootartchallenge.domain.repository.IChallengeRepository;
import org.delcom.ifs25030springbootartchallenge.domain.repository.IPromptRepository;
import org.delcom.ifs25030springbootartchallenge.domain.repository.IUserRepository;
import org.delcom.ifs25030springbootartchallenge.usecase.AuthUseCase;
import org.delcom.ifs25030springbootartchallenge.usecase.ChallengeUseCase;
import org.delcom.ifs25030springbootartchallenge.usecase.PromptUseCase;
import org.delcom.ifs25030springbootartchallenge.usecase.UserUseCase;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import javax.sql.DataSource;
import java.time.Clock;
import java.time.Duration;

/**
 * Composition root Spring: merakit dependency antar-layer.
 */
@Configuration
public class AppConfig {

    private static final String DEFAULT_MODEL = "gpt-4o-mini";

    @Bean
    public IUserRepository userRepository(DataSource dataSource) {
        SchemaInitializer.initialize(dataSource);
        return new JdbcUserRepository(dataSource);
    }

    @Bean
    public IChallengeRepository challengeRepository(DataSource dataSource) {
        return new JdbcChallengeRepository(dataSource);
    }

    @Bean
    public IPromptRepository promptRepository(DataSource dataSource) {
        return new JdbcPromptRepository(dataSource);
    }

    @Bean
    public Clock clock() {
        return Clock.systemDefaultZone();
    }

    /** AI + fallback template bila konfigurasi lengkap; selain itu template saja. */
    @Bean
    public IPromptGenerator promptGenerator(
            @Value("${app.ai.base-url:}") String baseUrl,
            @Value("${app.ai.api-key:}") String apiKey,
            @Value("${app.ai.model:}") String model,
            @Value("${app.ai.timeout-seconds:60}") int timeoutSeconds
    ) {
        IPromptGenerator template = new RuleBasedPromptGenerator();
        if (baseUrl.isBlank() || apiKey.isBlank()) {
            return template;
        }
        LlmClient client = new HttpLlmClient(baseUrl, apiKey, modelOrDefault(model),
                Duration.ofSeconds(timeoutSeconds));
        return new FallbackPromptGenerator(new LlmPromptGenerator(client), template);
    }

    static String modelOrDefault(String model) {
        return model == null || model.isBlank() ? DEFAULT_MODEL : model.trim();
    }

    /** Status AI untuk ditampilkan di UI (aktif atau mode template). */
    @Bean
    public AiStatus aiStatus(
            @Value("${app.ai.base-url:}") String baseUrl,
            @Value("${app.ai.api-key:}") String apiKey,
            @Value("${app.ai.model:}") String model
    ) {
        boolean enabled = !baseUrl.isBlank() && !apiKey.isBlank();
        return new AiStatus(enabled, enabled ? modelOrDefault(model) : "");
    }

    @Bean
    public ChallengeUseCase challengeUseCase(IChallengeRepository challenges, IPromptRepository prompts,
                                             IPromptGenerator generator, Clock clock) {
        return new ChallengeUseCase(challenges, prompts, generator, clock);
    }

    @Bean
    public PromptUseCase promptUseCase(IChallengeRepository challenges, IPromptRepository prompts,
                                       IPromptGenerator generator, Clock clock) {
        return new PromptUseCase(challenges, prompts, generator, clock);
    }

    @Bean
    public AuthUseCase authUseCase(IUserRepository userRepository) {
        return new AuthUseCase(userRepository);
    }

    @Bean
    public UserUseCase userUseCase(IUserRepository userRepository) {
        return new UserUseCase(userRepository);
    }

    @Bean
    public ChallengePresenter challengePresenter() {
        return new ChallengePresenter();
    }

    @Bean
    public FileStorage fileStorage(@Value("${app.upload-dir:uploads}") String uploadDir) {
        return new FileStorage(uploadDir);
    }

    @Bean
    public ApplicationRunner seedRootAdmin(
            AuthUseCase authUseCase,
            @Value("${app.root-username:admin}") String rootUsername,
            @Value("${app.root-password:admin}") String rootPassword
    ) {
        return args -> authUseCase.ensureRootAdmin(rootUsername, rootPassword);
    }

    @Bean
    public WebMvcConfigurer uploadResourceConfigurer(FileStorage fileStorage) {
        return new WebMvcConfigurer() {
            @Override
            public void addResourceHandlers(ResourceHandlerRegistry registry) {
                String location = "file:" + fileStorage.root().toString().replace('\\', '/') + "/";
                registry.addResourceHandler("/uploads/**").addResourceLocations(location);
            }
        };
    }
}
