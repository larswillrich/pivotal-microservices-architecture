package ifaMock;

import org.springframework.amqp.core.Queue;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.boot.autoconfigure.condition.ConditionalOnCloudPlatform;
import org.springframework.boot.cloud.CloudPlatform;
import org.springframework.cloud.Cloud;
import org.springframework.cloud.CloudFactory;
import org.springframework.cloud.service.common.AmqpServiceInfo;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;

/**
 * RabbitMQ setup.
 *
 * On Cloud Foundry the connection is taken from the bound service "IFACommunication".
 * Everywhere else Spring Boot auto-configures the connection from the
 * spring.rabbitmq.* properties (default: localhost:5672).
 */
@Configuration
public class RabbitConfig {

	/** API -> IFA: commands (newOrder, incrementStatus=..., getOrder=..., deleteOrder=...). */
	static final String COMMAND_QUEUE = "bestellCommandQueue";
	/** IFA -> API: order state as JSON. */
	static final String STATUS_QUEUE = "bestellStatusQueue";

	/** Declared by Spring AMQP's RabbitAdmin when the first connection is opened. */
	@Bean
	public Queue bestellCommandQueue() {
		return new Queue(COMMAND_QUEUE, false, false, false);
	}

	@Bean
	public Queue bestellStatusQueue() {
		return new Queue(STATUS_QUEUE, false, false, false);
	}

	@Bean
	@Primary
	@ConditionalOnCloudPlatform(CloudPlatform.CLOUD_FOUNDRY)
	public ConnectionFactory cloudFoundryConnectionFactory() {
		Cloud cloud = new CloudFactory().getCloud();
		AmqpServiceInfo serviceInfo = (AmqpServiceInfo) cloud.getServiceInfo("IFACommunication");
		return cloud.getServiceConnector(serviceInfo.getId(), ConnectionFactory.class, null);
	}

	@Bean
	public RabbitTemplate rabbitTemplate(ConnectionFactory connectionFactory) {
		return new RabbitTemplate(connectionFactory);
	}
}
