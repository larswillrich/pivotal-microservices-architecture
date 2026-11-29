package ifaApi;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.util.Arrays;
import java.util.List;

import org.junit.After;
import org.junit.Test;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

public class BestellungJsonTest {

	@After
	public void clearStore() {
		Bestellung.bestellungen.clear();
	}

	@Test
	public void emptyStoreSerializesToEmptyArray() throws Exception {
		assertEquals("[]", Bestellung.getAllOrdersAsJSON());
	}

	@Test
	public void ordersAreSerializedSortedById() throws Exception {
		for (int i = 0; i < 5; i++) {
			Bestellung b = new Bestellung();
			Bestellung.bestellungen.put(b.getID(), b);
		}

		JsonNode array = new ObjectMapper().readTree(Bestellung.getAllOrdersAsJSON());
		assertEquals(5, array.size());

		List<String> ids = Arrays.asList(
				array.get(0).get("id").asText(), array.get(1).get("id").asText(),
				array.get(2).get("id").asText(), array.get(3).get("id").asText(),
				array.get(4).get("id").asText());
		for (int i = 1; i < ids.size(); i++)
			assertTrue(ids + " is not sorted", ids.get(i - 1).compareTo(ids.get(i)) < 0);
	}
}
