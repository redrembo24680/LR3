package util;

import java.util.InputMismatchException;
import java.util.Scanner;

public final class Inputs {
    private Inputs(){}

    public static int readInt(Scanner sc, String prompt, int min, int max) {
        while (true) {
            System.out.print(prompt + " ");
            try {
                int v = Integer.parseInt(sc.nextLine().trim());
                if (v < min || v > max) {
                    System.out.println("Введіть число в діапазоні [" + min + ", " + max + "].");
                    continue;
                }
                return v;
            } catch (NumberFormatException | InputMismatchException e) {
                System.out.println("Некоректне число. Спробуйте ще раз.");
            }
        }
    }

    public static String readNonEmpty(Scanner sc, String prompt) {
        while (true) {
            System.out.print(prompt + " ");
            String s = sc.nextLine().trim();
            if (!s.isEmpty()) return s;
            System.out.println("Рядок не може бути порожнім.");
        }
    }
}
