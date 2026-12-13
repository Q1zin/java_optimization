import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class Item {
    private int value;

    public Item(int value) {
        this.value = value;
    }

    public static List<Item> sort(List<Item> list) {
        if (list.size() <= 1) {
            return list;
        }

        int mid = list.size() / 2;
        List<Item> left = sort(list.subList(0, mid));
        List<Item> right = sort(list.subList(mid, list.size()));

        List<Item> result = new ArrayList<>();
        int i = 0;
        int j = 0;
        while (i < left.size() && j < right.size()) {
            if (left.get(i).value <= right.get(j).value) {
                result.add(left.get(i++));
            } else {
                result.add(right.get(j++));
            }
        }
        while (i < left.size()) {
            result.add(left.get(i++));
        }
        while (j < right.size()) {
            result.add(right.get(j++));
        }
        return result;
    }

    public static void main(String[] args) {
        Random random = new Random();
        List<Item> list = new ArrayList<>();
        for (int i = 0; i < 10; i++) {
            list.add(new Item(random.nextInt(100)));
        }

        list = sort(list);

        for (Item item : list) {
            System.out.println(item.value);
        }

        // Iterator<Item> iterator = list.iterator();

        // while (iterator.hasNext()) {
        //     Item item = iterator.next();
        //     System.out.println(item.value);
        // }
    }
}
