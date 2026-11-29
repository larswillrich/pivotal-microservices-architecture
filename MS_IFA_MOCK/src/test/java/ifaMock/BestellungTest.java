package ifaMock;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.util.HashSet;
import java.util.Set;

import org.junit.Test;

public class BestellungTest {

	@Test
	public void generatedIdsAreSixUppercaseLetters() {
		for (int i = 0; i < 100; i++) {
			String id = Bestellung.getRandomID();
			assertTrue(id, id.matches("[A-Z]{6}"));
		}
	}

	@Test
	public void newOrderStartsAtFirstStatus() {
		Bestellung a = new Bestellung();
		assertEquals(Bestellung.STATUS.EINGEGANGEN, a.getCurrentStatus());
		assertEquals(0, a.getPercentage());
	}

	@Test
	public void newIdsDoNotCollideWithExistingOrders() {
		Set<String> existing = new HashSet<>();
		for (int i = 0; i < 50; i++) {
			Bestellung b = new Bestellung();
			Bestellung.bestellungen.put(b.getID(), b);
			existing.add(b.getID());
		}
		assertEquals(50, existing.size());
		Bestellung.bestellungen.clear();
	}

	@Test
	public void incrementWalksThroughStatusesWithProgress() {
		Bestellung b = new Bestellung();
		int[] expected = { 28, 42, 57, 71, 85, 100 };
		Bestellung.STATUS[] values = Bestellung.STATUS.values();
		for (int i = 0; i < expected.length; i++) {
			assertEquals(values[i + 1], b.increment());
			assertEquals(expected[i], b.getPercentage());
		}
	}

	@Test
	public void percentageIsSpreadEvenlyOverSteps() {
		assertEquals(100, Bestellung.percentageFor(Bestellung.STATUS.EMPFANGEN));
		Set<Integer> seen = new HashSet<>();
		for (Bestellung.STATUS s : Bestellung.STATUS.values()) {
			int p = Bestellung.percentageFor(s);
			assertTrue("percentage out of range: " + p, p >= 0 && p <= 100);
			seen.add(p);
		}
		assertEquals(Bestellung.STATUS.values().length, seen.size());
	}
}
