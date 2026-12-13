public class Main {
    private int value = 228;

    public int getValue() {
        return value;
    }

    public static int stringLength(String text) {
        return text.length();
    }

    public static int getGetValue(Main object) {
        return object.getValue();
    }

    public static void setValue(Main object, int newValue) {
        object.value = newValue;
    }

    public static void main(String[] args) {
        System.out.println(stringLength("Ку, как дела?"));

        Main object = new Main();
        System.out.println(getGetValue(object));

        setValue(object, 100);
        System.out.println(getGetValue(object));
    }
}
