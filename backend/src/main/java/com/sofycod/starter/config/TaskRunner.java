package com.sofycod.starter.config;

import com.sofycod.starter.service.SeedService;
import java.util.Optional;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.stereotype.Component;

/**
 * One-off commands that run the application without serving: start it with {@code --app.task=seed}
 * or {@code --app.task=migrate}, usually with {@code --spring.main.web-application-type=none}. The
 * database migrations have already run by the time this runs (Flyway runs at start and a failed
 * migration stops the start), so "migrate" only reports and exits. "seed" creates one administrator
 * and prints the generated password once.
 */
@Component
@ConditionalOnExpression("'${app.task:}' != ''")
public class TaskRunner implements ApplicationRunner {

  private final AppProperties props;
  private final SeedService seed;
  private final ConfigurableApplicationContext context;

  public TaskRunner(AppProperties props, SeedService seed, ConfigurableApplicationContext context) {
    this.props = props;
    this.seed = seed;
    this.context = context;
  }

  @Override
  public void run(ApplicationArguments args) {
    int code = 0;
    switch (props.task()) {
      case "migrate" -> System.out.println("Migrations are applied.");
      case "seed" -> seedAdmin();
      default -> {
        System.err.println("Unknown task: " + props.task() + " (use migrate or seed)");
        code = 2;
      }
    }
    int exit = code;
    System.exit(SpringApplication.exit(context, () -> exit));
  }

  private void seedAdmin() {
    Optional<String> password = seed.createAdmin();
    if (password.isEmpty()) {
      System.out.println("An administrator already exists. Nothing was created.");
      return;
    }
    System.out.println("Administrator created.");
    System.out.println("  e-mail:   " + props.seedAdminEmail());
    System.out.println("  password: " + password.get());
    System.out.println("Save this password now: it is shown only once and is not stored.");
  }
}
