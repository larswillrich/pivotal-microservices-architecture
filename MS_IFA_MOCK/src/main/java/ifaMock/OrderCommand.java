package ifaMock;

/**
 * A command sent by MS_IFA_API on the command queue, parsed from its text form:
 * <ul>
 * <li>{@code newOrder}</li>
 * <li>{@code incrementStatus=<id>}</li>
 * <li>{@code getOrder=<id>}</li>
 * <li>{@code deleteOrder=<id>}</li>
 * </ul>
 * Anything else is parsed as {@link Type#UNKNOWN}.
 */
public final class OrderCommand {

	public enum Type {
		NEW_ORDER, INCREMENT_STATUS, GET_ORDER, DELETE_ORDER, UNKNOWN
	}

	static final String NEW_ORDER = "newOrder";
	static final String INCREMENT_STATUS = "incrementStatus=";
	static final String GET_ORDER = "getOrder=";
	static final String DELETE_ORDER = "deleteOrder=";

	private final Type type;
	private final String orderId;

	private OrderCommand(Type type, String orderId) {
		this.type = type;
		this.orderId = orderId;
	}

	public static OrderCommand parse(String message) {
		if (message == null)
			return new OrderCommand(Type.UNKNOWN, null);
		if (message.startsWith(NEW_ORDER))
			return new OrderCommand(Type.NEW_ORDER, null);
		if (message.startsWith(INCREMENT_STATUS))
			return new OrderCommand(Type.INCREMENT_STATUS, idAfter(message, INCREMENT_STATUS));
		if (message.startsWith(GET_ORDER))
			return new OrderCommand(Type.GET_ORDER, idAfter(message, GET_ORDER));
		if (message.startsWith(DELETE_ORDER))
			return new OrderCommand(Type.DELETE_ORDER, idAfter(message, DELETE_ORDER));
		return new OrderCommand(Type.UNKNOWN, null);
	}

	private static String idAfter(String message, String prefix) {
		return message.substring(prefix.length());
	}

	public Type getType() {
		return type;
	}

	/** The order ID for commands that address an order, otherwise {@code null}. */
	public String getOrderId() {
		return orderId;
	}
}
