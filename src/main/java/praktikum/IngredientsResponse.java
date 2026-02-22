package praktikum;

import java.util.List;

public class IngredientsResponse {
    private boolean success;
    private List<IngredientData> data;

    public static class IngredientData {
        private String _id;
        private String name;
        private String type;

        public String get_id() { return _id; }
    }

    public boolean isSuccess() { return success; }
    public List<IngredientData> getData() { return data; }
}