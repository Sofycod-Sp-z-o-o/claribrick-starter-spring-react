package com.sofycod.starter.config;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.ViewControllerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import org.springframework.web.servlet.resource.PathResourceResolver;

/**
 * Serves the built frontend (a static bundle) from {@code app.static-dir} next to /api. A path that
 * is not a file answers index.html so the single-page app can route it; /api/... never does (it
 * stays a 404 problem+json).
 */
@Configuration
public class StaticFrontendConfig implements WebMvcConfigurer {

  private final AppProperties props;

  public StaticFrontendConfig(AppProperties props) {
    this.props = props;
  }

  @Override
  public void addViewControllers(ViewControllerRegistry registry) {
    // The resource handler ignores an empty path, so "/" is forwarded to the page itself.
    if (Files.isDirectory(Path.of(props.staticDir()).toAbsolutePath().normalize())) {
      registry.addViewController("/").setViewName("forward:/index.html");
    }
  }

  @Override
  public void addResourceHandlers(ResourceHandlerRegistry registry) {
    Path root = Path.of(props.staticDir()).toAbsolutePath().normalize();
    if (!Files.isDirectory(root)) {
      return;
    }
    registry
        .addResourceHandler("/**")
        .addResourceLocations(root.toUri().toString())
        .resourceChain(true)
        .addResolver(
            new PathResourceResolver() {
              @Override
              protected Resource getResource(String resourcePath, Resource location)
                  throws IOException {
                if (resourcePath.startsWith("api/") || resourcePath.equals("api")) {
                  return null;
                }
                Resource requested = location.createRelative(resourcePath);
                if (requested.exists() && requested.isReadable() && !resourcePath.isEmpty()) {
                  return requested;
                }
                FileSystemResource index = new FileSystemResource(root.resolve("index.html"));
                return index.exists() ? index : null;
              }
            });
  }
}
