import json
import unittest
from collections import Counter
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
RESOURCES = ROOT / "src" / "main" / "resources"


def read_json(relative_path):
    return json.loads((RESOURCES / relative_path).read_text(encoding="utf-8"))


class BloodFeatureResourceTests(unittest.TestCase):
    def test_blood_pearl_drop_chance_is_thirty_percent(self):
        loot = read_json("data/better-z1/loot_tables/entities/blood_zombie.json")
        chances = [
            condition["chance"]
            for pool in loot["pools"]
            for condition in pool.get("conditions", [])
            if condition.get("condition") == "minecraft:random_chance"
            and any(entry.get("name") == "better-z1:blood_pearl" for entry in pool.get("entries", []))
        ]
        self.assertEqual(chances, [0.3])

    def test_bloody_iron_ingot_recipe_uses_eight_pearls_and_one_iron_ingot(self):
        recipe = read_json("data/better-z1/recipes/bloody_iron_ingot.json")
        self.assertEqual(recipe["type"], "minecraft:crafting_shapeless")
        ingredients = Counter(item for ingredient in recipe["ingredients"] for item in ingredient.get("items", [ingredient.get("item")]))
        self.assertEqual(ingredients, Counter({"better-z1:blood_pearl": 8, "minecraft:iron_ingot": 1}))
        self.assertEqual(recipe["result"]["item"], "better-z1:bloody_iron_ingot")

    def test_bloody_iron_block_recipe_uses_nine_ingots(self):
        recipe = read_json("data/better-z1/recipes/bloody_iron_block.json")
        self.assertEqual(recipe["type"], "minecraft:crafting_shapeless")
        ingredients = Counter(item for ingredient in recipe["ingredients"] for item in ingredient.get("items", [ingredient.get("item")]))
        self.assertEqual(ingredients, Counter({"better-z1:bloody_iron_ingot": 9}))
        self.assertEqual(recipe["result"]["item"], "better-z1:bloody_iron_block")


if __name__ == "__main__":
    unittest.main()
