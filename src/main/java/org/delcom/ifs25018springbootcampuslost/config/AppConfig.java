package org.delcom.ifs25018springbootcampuslost.config;

import org.delcom.ifs25018springbootcampuslost.adapter.ai.OpenAiReportService;
import org.delcom.ifs25018springbootcampuslost.adapter.ai.InMemoryReportAiService;
import org.delcom.ifs25018springbootcampuslost.adapter.presenter.ReportPresenter;
import org.delcom.ifs25018springbootcampuslost.adapter.repository.JdbcAlertRepository;
import org.delcom.ifs25018springbootcampuslost.adapter.repository.JdbcReportRepository;
import org.delcom.ifs25018springbootcampuslost.adapter.repository.JdbcUserRepository;
import org.delcom.ifs25018springbootcampuslost.adapter.repository.SchemaInitializer;
import org.delcom.ifs25018springbootcampuslost.adapter.storage.FileStorage;
import org.delcom.ifs25018springbootcampuslost.domain.repository.IReportAiService;
import org.delcom.ifs25018springbootcampuslost.domain.repository.IAlertRepository;
import org.delcom.ifs25018springbootcampuslost.domain.repository.IReportRepository;
import org.delcom.ifs25018springbootcampuslost.domain.repository.IUserRepository;
import org.delcom.ifs25018springbootcampuslost.usecase.AlertUseCase;
import org.delcom.ifs25018springbootcampuslost.usecase.AuthUseCase;
import org.delcom.ifs25018springbootcampuslost.usecase.AutoMatchService;
import org.delcom.ifs25018springbootcampuslost.usecase.ReportUseCase;
import org.delcom.ifs25018springbootcampuslost.usecase.UserUseCase;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import javax.sql.DataSource;
import java.time.Duration;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

@Configuration
public class AppConfig {

    @Bean
    public IUserRepository userRepository(DataSource dataSource) {
        SchemaInitializer.initialize(dataSource);
        return new JdbcUserRepository(dataSource);
    }

    @Bean
    public IReportRepository reportRepository(DataSource dataSource) {
        return new JdbcReportRepository(dataSource);
    }

    /**
     * Memakai API OpenAI-compatible bila OPENAI_ENDPOINT, OPENAI_KEY, dan OPENAI_MODEL terisi;
     * jika ada yang kosong, jatuh ke pencocokan kata kunci lokal sehingga aplikasi (dan CI)
     * tetap berjalan tanpa memanggil API nyata.
     */
    @Bean
    public IReportAiService reportAiService(
            @Value("${app.openai.endpoint:}") String endpoint,
            @Value("${app.openai.key:}") String apiKey,
            @Value("${app.openai.model:}") String model,
            @Value("${app.openai.timeout-seconds:30}") long timeoutSeconds
    ) {
        if (endpoint.isBlank() || apiKey.isBlank() || model.isBlank()) {
            return new InMemoryReportAiService();
        }
        return new OpenAiReportService(endpoint, apiKey, model, Duration.ofSeconds(timeoutSeconds));
    }

    @Bean
    public ReportUseCase reportUseCase(IReportRepository reportRepository, IReportAiService reportAiService) {
        return new ReportUseCase(reportRepository, reportAiService);
    }

    @Bean
    public IAlertRepository alertRepository(DataSource dataSource) {
        return new JdbcAlertRepository(dataSource);
    }

    @Bean
    public AlertUseCase alertUseCase(IAlertRepository alertRepository) {
        return new AlertUseCase(alertRepository);
    }

    /**
     * Pencocokan otomatis saat laporan dibuat. Berjalan di latar belakang; bila AI utama gagal,
     * dipakai pencocokan kata kunci lokal sebagai cadangan.
     */
    @Bean(destroyMethod = "shutdown")
    public AutoMatchService autoMatchService(
            IReportRepository reportRepository,
            ReportUseCase reportUseCase,
            IAlertRepository alertRepository,
            @Value("${app.ai.auto-match-min-score:50}") int minScore
    ) {
        ReportUseCase fallback = new ReportUseCase(reportRepository, new InMemoryReportAiService());
        ExecutorService executor = Executors.newFixedThreadPool(2, runnable -> {
            Thread thread = new Thread(runnable, "auto-match");
            thread.setDaemon(true);
            return thread;
        });
        return new AutoMatchService(reportUseCase, fallback, alertRepository, minScore, executor);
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
    public ReportPresenter reportPresenter() {
        return new ReportPresenter();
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

    /** Data contoh awal (idempoten: hanya mengisi bila belum ada laporan). */
    @Bean
    public ApplicationRunner seedSampleReports(
            AuthUseCase authUseCase,
            ReportUseCase reportUseCase,
            @Value("${app.root-username:admin}") String rootUsername,
            @Value("${app.root-password:admin}") String rootPassword,
            @Value("${app.seed-sample-reports:true}") boolean enabled
    ) {
        return args -> {
            if (enabled) {
                int rootId = authUseCase.ensureRootAdmin(rootUsername, rootPassword).getId();
                reportUseCase.seedSamples(rootId);
            }
        };
    }

    @Bean
    public WebMvcConfigurer uploadResourceConfigurer(FileStorage fileStorage) {
        return new WebMvcConfigurer() {
            @Override
            public void addResourceHandlers(ResourceHandlerRegistry registry) {
                String location = fileStorage.getBaseDir().toUri().toString();
                registry.addResourceHandler("/uploads/**")
                        .addResourceLocations(location)
                        .setCachePeriod(31536000);
            }
        };
    }
}

