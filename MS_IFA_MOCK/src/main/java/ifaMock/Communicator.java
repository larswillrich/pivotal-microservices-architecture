package ifaMock;

import javax.annotation.PostConstruct;

import org.springframework.amqp.rabbit.annotation.RabbitHandler;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.stereotype.Component;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

@Component
@EnableScheduling
@RabbitListener(queues = RabbitConfig.COMMAND_QUEUE)
public class Communicator {

	@PostConstruct
	public void announceOnStartup() {
		sendMessage("hello bestellStatusQueue from mock!!");
	}

	@RabbitHandler
	public void process(@Payload String message) {

		System.out.println(" [x] IFA Received '" + message + "'");

		OrderCommand command = OrderCommand.parse(message);
		Bestellung bestellung = null;

		switch (command.getType()) {
		case NEW_ORDER:
			bestellung = new Bestellung();
			Bestellung.bestellungen.put(bestellung.getID(), bestellung);
			break;
		case INCREMENT_STATUS:
			// Unknown IDs are ignored; throwing here would make the listener requeue the message forever.
			bestellung = Bestellung.bestellungen.get(command.getOrderId());
			if (bestellung != null)
				bestellung.increment();
			break;
		case GET_ORDER:
			bestellung = Bestellung.bestellungen.get(command.getOrderId());
			break;
		case DELETE_ORDER:
			Bestellung.bestellungen.remove(command.getOrderId());
			break;
		default:
			System.out.println(" [x] IFA ignored unknown command '" + message + "'");
			break;
		}

		if (bestellung == null)
			return;

		// send order
		ObjectMapper mapper = new ObjectMapper();
		try {
			sendMessage(mapper.writeValueAsString(bestellung));
		} catch (JsonProcessingException e) {
			e.printStackTrace();
		}
	}

	@Autowired
	private RabbitTemplate rabbitTemplate;

	public void sendMessage(String message) {
		this.rabbitTemplate.convertAndSend(RabbitConfig.STATUS_QUEUE, message);
		System.out.println(" [x] mock Sent '" + message + "'");
	}
}
