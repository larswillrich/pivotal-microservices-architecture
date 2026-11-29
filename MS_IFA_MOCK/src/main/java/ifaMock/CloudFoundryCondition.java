package ifaMock;

import org.springframework.boot.cloud.CloudPlatform;
import org.springframework.context.annotation.Condition;
import org.springframework.context.annotation.ConditionContext;
import org.springframework.core.type.AnnotatedTypeMetadata;

/**
 * Matches when the application runs on Cloud Foundry.
 *
 * Replaces {@code @ConditionalOnCloudPlatform}, which is not available in
 * Spring Boot 1.4.0 (the class is missing from spring-boot-autoconfigure).
 * The check itself is the same one Spring Boot uses internally.
 */
public class CloudFoundryCondition implements Condition {

	@Override
	public boolean matches(ConditionContext context, AnnotatedTypeMetadata metadata) {
		return CloudPlatform.CLOUD_FOUNDRY.isActive(context.getEnvironment());
	}
}
