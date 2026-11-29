package ifaMock;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import org.junit.Test;

public class OrderCommandTest {

	@Test
	public void parsesNewOrder() {
		OrderCommand c = OrderCommand.parse("newOrder");
		assertEquals(OrderCommand.Type.NEW_ORDER, c.getType());
		assertNull(c.getOrderId());
	}

	@Test
	public void parsesCommandsWithOrderId() {
		assertCommand("incrementStatus=ABCDEF", OrderCommand.Type.INCREMENT_STATUS, "ABCDEF");
		assertCommand("getOrder=XYZQWE", OrderCommand.Type.GET_ORDER, "XYZQWE");
		assertCommand("deleteOrder=QWERTY", OrderCommand.Type.DELETE_ORDER, "QWERTY");
	}

	@Test
	public void unknownAndNullMessagesAreUnknown() {
		assertEquals(OrderCommand.Type.UNKNOWN, OrderCommand.parse("hello").getType());
		assertEquals(OrderCommand.Type.UNKNOWN, OrderCommand.parse("").getType());
		assertEquals(OrderCommand.Type.UNKNOWN, OrderCommand.parse(null).getType());
	}

	private static void assertCommand(String message, OrderCommand.Type type, String id) {
		OrderCommand c = OrderCommand.parse(message);
		assertEquals(message, type, c.getType());
		assertEquals(message, id, c.getOrderId());
	}
}
