package org.delcom.ifs25018springbootcampuslost;

import com.vaadin.flow.component.dependency.StyleSheet;
import com.vaadin.flow.component.page.AppShellConfigurator;
import com.vaadin.flow.component.page.Meta;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.theme.lumo.Lumo;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
@StyleSheet(Lumo.STYLESHEET)
@StyleSheet("styles.css")
@PageTitle("CampusLost - Barang Hilang & Temuan Kampus")
@Meta(name = "description", content = "Aplikasi pelaporan barang hilang dan temuan di kampus (CampusLost) berbasis Spring Boot, Vaadin, PostgreSQL, dan AI.")
public class App implements AppShellConfigurator {

    public static void main(String[] args) {
        DotEnv.load();
        SpringApplication.run(App.class, args);
    }
}

