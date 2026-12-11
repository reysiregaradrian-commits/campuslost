package org.delcom.ifs25018springbootcampuslost;

import org.delcom.ifs25018springbootcampuslost.config.AppConfig;

import org.delcom.ifs25018springbootcampuslost.adapter.ai.OpenAiReportService;
import org.delcom.ifs25018springbootcampuslost.adapter.ai.InMemoryReportAiService;
import org.delcom.ifs25018springbootcampuslost.adapter.presenter.ReportPresenter;
import org.delcom.ifs25018springbootcampuslost.adapter.storage.FileStorage;
import org.delcom.ifs25018springbootcampuslost.domain.repository.IReportAiService;
import org.delcom.ifs25018springbootcampuslost.domain.repository.IReportRepository;
import org.delcom.ifs25018springbootcampuslost.domain.repository.IUserRepository;
import org.delcom.ifs25018springbootcampuslost.usecase.AuthUseCase;
import org.delcom.ifs25018springbootcampuslost.usecase.ReportUseCase;
import org.delcom.ifs25018springbootcampuslost.usecase.UserUseCase;
import org.h2.jdbcx.JdbcDataSource;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;

import javax.sql.DataSource;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AppConfigTest {

    @TempDir
    Path tempDir;

    @Test
    void wiresBeans() throws Exception {
        AppConfig config = new AppConfig();
        DataSource dataSource = createDataSource();

        IUserRepository userRepository = config.userRepository(dataSource);
        IReportRepository reportRepository = config.reportRepository(dataSource);
        IReportAiService keywordAssistant = config.reportAiService("http://localhost", "  ", "m", 5);
        IReportAiService noEndpoint = config.reportAiService("", "kunci", "m", 5);
        IReportAiService noModel = config.reportAiService("http://localhost", "kunci", " ", 5);
        IReportAiService openAiAssistant = config.reportAiService("http://localhost", " kunci ", "gpt-x", 5);
        ReportUseCase reportUseCase = config.reportUseCase(reportRepository, keywordAssistant);
        AuthUseCase authUseCase = config.authUseCase(userRepository);
        UserUseCase userUseCase = config.userUseCase(userRepository);
        ReportPresenter presenter = config.reportPresenter();
        FileStorage fileStorage = config.fileStorage(tempDir.toString());

        assertNotNull(userRepository);
        assertNotNull(reportRepository);
        assertNotNull(reportUseCase);
        assertNotNull(authUseCase);
        assertNotNull(userUseCase);
        assertNotNull(presenter);
        assertNotNull(fileStorage);
        assertInstanceOf(IReportRepository.class, reportRepository);
        assertInstanceOf(InMemoryReportAiService.class, keywordAssistant);
        assertInstanceOf(InMemoryReportAiService.class, noEndpoint);
        assertInstanceOf(InMemoryReportAiService.class, noModel);
        assertInstanceOf(OpenAiReportService.class, openAiAssistant);
        assertEquals("AI OpenAI-compatible (gpt-x)", openAiAssistant.getName());

        config.seedRootAdmin(authUseCase, "admin", "admin")
                .run(new DefaultApplicationArguments());

        config.seedSampleReports(authUseCase, reportUseCase, "admin", "admin", false)
                .run(new DefaultApplicationArguments());
        assertEquals(0, reportUseCase.getAllReports().size());
        config.seedSampleReports(authUseCase, reportUseCase, "admin", "admin", true)
                .run(new DefaultApplicationArguments());
        assertEquals(5, reportUseCase.getAllReports().size());

        ResourceHandlerRegistry registry = mock(ResourceHandlerRegistry.class);
        var registration = mock(org.springframework.web.servlet.config.annotation.ResourceHandlerRegistration.class);
        when(registry.addResourceHandler(anyString())).thenReturn(registration);
        when(registration.addResourceLocations(anyString())).thenReturn(registration);
        config.uploadResourceConfigurer(fileStorage).addResourceHandlers(registry);
        verify(registry).addResourceHandler("/uploads/**");
        verify(registration).addResourceLocations(anyString());
        verify(registration).setCachePeriod(31536000);
    }

    private DataSource createDataSource() {
        JdbcDataSource dataSource = new JdbcDataSource();
        dataSource.setURL("jdbc:h2:mem:appconfig_" + System.nanoTime() + ";MODE=PostgreSQL;DB_CLOSE_DELAY=-1;DATABASE_TO_LOWER=TRUE");
        dataSource.setUser("sa");
        dataSource.setPassword("");
        return dataSource;
    }
}

