package utility;

import static org.junit.jupiter.api.Assertions.*;

import java.math.BigDecimal;
import java.util.Scanner;

import org.junit.jupiter.api.Test;

class InputTest {

    @Test
    void shouldReadValidInteger() {

        Input input = new Input(new Scanner("25\n"));

        assertEquals(25, input.readInt("Enter number: "));
    }

    @Test
    void shouldRecoverFromInvalidInteger() {

        Input input = new Input(new Scanner("abc\n25\n"));

        assertEquals(25, input.readInt("Enter number: "));
    }

    @Test
    void shouldRecoverFromMultipleInvalidIntegers() {

        Input input = new Input(
                new Scanner("abc\nhello\n5.5\n25\n")
        );

        assertEquals(25, input.readInt("Enter number: "));
    }

    @Test
    void shouldTrimIntegerInput() {

        Input input = new Input(new Scanner("   25   \n"));

        assertEquals(25, input.readInt("Enter number: "));
    }

    @Test
    void shouldReadValidLong() {

        Input input = new Input(
                new Scanner("5000000000\n")
        );

        assertEquals(
                5000000000L,
                input.readLong("Enter account number: ")
        );
    }

    @Test
    void shouldRecoverFromInvalidLong() {

        Input input = new Input(new Scanner("abc\n1000\n"));

        assertEquals(
                1000L,
                input.readLong("Enter account number: ")
        );
    }

    @Test
    void shouldReadValidBigDecimal() {

        Input input = new Input(new Scanner("500.25\n"));

        assertEquals(
                new BigDecimal("500.25"),
                input.readBigDecimal("Enter amount: ")
        );
    }

    @Test
    void shouldRecoverFromInvalidBigDecimal() {

        Input input = new Input(new Scanner("abc\n500.25\n"));

        assertEquals(
                new BigDecimal("500.25"),
                input.readBigDecimal("Enter amount: ")
        );
    }

    @Test
    void shouldReadValidString() {

        Input input = new Input(new Scanner("Javier\n"));

        assertEquals("Javier", input.readString("Enter name: "));
    }

    @Test
    void shouldTrimStringInput() {

        Input input = new Input(new Scanner("   Javier   \n"));

        assertEquals("Javier", input.readString("Enter name: "));
    }

    @Test
    void shouldRejectEmptyString() {

        Input input = new Input(new Scanner("\nJavier\n"));

        assertEquals("Javier", input.readString("Enter name: "));
    }

    @Test
    void shouldRejectBlankString() {

        Input input = new Input(new Scanner("   \nJavier\n"));

        assertEquals("Javier", input.readString("Enter name: "));
    }

    @Test
    void shouldAcceptValidMenuChoice() {

        Input input = new Input(new Scanner("5\n"));

        assertEquals(5, input.readMenuChoice("Choice: ", 1, 9));
    }

    @Test
    void shouldRejectMenuChoiceBelowMinimum() {

        Input input = new Input(new Scanner("0\n5\n"));

        assertEquals(5, input.readMenuChoice("Choice: ", 1, 9));
    }

    @Test
    void shouldRejectMenuChoiceAboveMaximum() {

        Input input = new Input(new Scanner("10\n5\n"));

        assertEquals(5, input.readMenuChoice("Choice: ", 1, 9));
    }

    @Test
    void shouldAcceptMinimumMenuChoice() {

        Input input = new Input(new Scanner("1\n"));

        assertEquals(1, input.readMenuChoice("Choice: ", 1, 9));
    }

    @Test
    void shouldAcceptMaximumMenuChoice() {

        Input input = new Input(new Scanner("9\n"));

        assertEquals(9, input.readMenuChoice("Choice: ", 1, 9));
    }

    @Test
    void shouldRecoverFromMultipleInvalidMenuChoices() {

        Input input = new Input(
                new Scanner("abc\n0\n10\n-1\n5\n")
        );

        assertEquals(5, input.readMenuChoice("Choice: ", 1, 9));
    }
}