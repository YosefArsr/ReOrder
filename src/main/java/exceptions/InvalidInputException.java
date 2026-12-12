package exceptions;

public class InvalidInputException extends Exception {

    //It handles custom exception messages for invalid inputs and validations.
    public InvalidInputException(String message) {
        super(message);
    }
}