INSERT INTO allergies (name, description) VALUES
    ('Milk', 'Dairy products and milk-derived ingredients.'),
    ('Peanuts', 'Peanuts and ingredients made from peanuts.'),
    ('Tree Nuts', 'Nuts such as almonds, cashews, and walnuts.'),
    ('Eggs', 'Eggs and ingredients made from eggs.'),
    ('Soy', 'Soybeans and soybean-derived ingredients.'),
    ('Wheat', 'Wheat and ingredients made from wheat.'),
    ('Fish', 'Finned fish such as salmon, tuna, and cod.'),
    ('Shellfish', 'Shellfish such as shrimp, crab, and lobster.')
ON DUPLICATE KEY UPDATE id = id;

-- Join by name so existing catalogs keep their IDs.
CREATE TABLE IF NOT EXISTS foodmed_migrations (name VARCHAR(100) PRIMARY KEY);

INSERT INTO allergen_terms (allergy_id, term, normalized_term)
SELECT allergy.id, seed.term, LOWER(seed.term)
FROM (
    SELECT 'Milk' AS allergy_name, 'Milk' AS term
    UNION ALL
    SELECT 'Milk', 'Whey'
    UNION ALL
    SELECT 'Milk', 'Casein'
    UNION ALL
    SELECT 'Milk', 'Lactose'
    UNION ALL
    SELECT 'Milk', 'Milk powder'
    UNION ALL
    SELECT 'Milk', 'Milk solids'
    UNION ALL
    SELECT 'Milk', 'Butter'
    UNION ALL
    SELECT 'Milk', 'Cream'
    UNION ALL
    SELECT 'Peanuts', 'Peanut'
    UNION ALL
    SELECT 'Peanuts', 'Groundnut'
    UNION ALL
    SELECT 'Peanuts', 'Peanut flour'
    UNION ALL
    SELECT 'Peanuts', 'Peanut butter'
    UNION ALL
    SELECT 'Peanuts', 'Peanuts'
    UNION ALL
    SELECT 'Peanuts', 'Groundnuts'
    UNION ALL
    SELECT 'Tree Nuts', 'Almond'
    UNION ALL
    SELECT 'Tree Nuts', 'Cashew'
    UNION ALL
    SELECT 'Tree Nuts', 'Walnut'
    UNION ALL
    SELECT 'Tree Nuts', 'Pistachio'
    UNION ALL
    SELECT 'Tree Nuts', 'Hazelnut'
    UNION ALL
    SELECT 'Tree Nuts', 'Pecan'
    UNION ALL
    SELECT 'Tree Nuts', 'Almonds'
    UNION ALL
    SELECT 'Tree Nuts', 'Cashews'
    UNION ALL
    SELECT 'Tree Nuts', 'Walnuts'
    UNION ALL
    SELECT 'Tree Nuts', 'Pistachios'
    UNION ALL
    SELECT 'Tree Nuts', 'Hazelnuts'
    UNION ALL
    SELECT 'Tree Nuts', 'Pecans'
    UNION ALL
    SELECT 'Eggs', 'Egg'
    UNION ALL
    SELECT 'Eggs', 'Egg white'
    UNION ALL
    SELECT 'Eggs', 'Egg yolk'
    UNION ALL
    SELECT 'Eggs', 'Albumin'
    UNION ALL
    SELECT 'Eggs', 'Eggs'
    UNION ALL
    SELECT 'Eggs', 'Egg whites'
    UNION ALL
    SELECT 'Eggs', 'Egg yolks'
    UNION ALL
    SELECT 'Soy', 'Soy'
    UNION ALL
    SELECT 'Soy', 'Soya'
    UNION ALL
    SELECT 'Soy', 'Soybean'
    UNION ALL
    SELECT 'Soy', 'Soy protein'
    UNION ALL
    SELECT 'Soy', 'Soy flour'
    UNION ALL
    SELECT 'Soy', 'Soybeans'
    UNION ALL
    SELECT 'Wheat', 'Wheat'
    UNION ALL
    SELECT 'Wheat', 'Wheat flour'
    UNION ALL
    SELECT 'Wheat', 'Gluten'
    UNION ALL
    SELECT 'Wheat', 'Semolina'
    UNION ALL
    SELECT 'Wheat', 'Durum wheat'
    UNION ALL
    SELECT 'Fish', 'Fish'
    UNION ALL
    SELECT 'Fish', 'Fish oil'
    UNION ALL
    SELECT 'Fish', 'Fish protein'
    UNION ALL
    SELECT 'Shellfish', 'Shrimp'
    UNION ALL
    SELECT 'Shellfish', 'Prawn'
    UNION ALL
    SELECT 'Shellfish', 'Crab'
    UNION ALL
    SELECT 'Shellfish', 'Lobster'
    UNION ALL
    SELECT 'Shellfish', 'Crustacean'
    UNION ALL
    SELECT 'Shellfish', 'Prawns'
    UNION ALL
    SELECT 'Shellfish', 'Crustaceans'
) AS seed
JOIN allergies AS allergy ON allergy.name = seed.allergy_name
WHERE NOT EXISTS (SELECT 1 FROM foodmed_migrations WHERE name = 'initial-allergen-terms')
ON DUPLICATE KEY UPDATE id = allergen_terms.id;

INSERT INTO foodmed_migrations (name) VALUES ('initial-allergen-terms')
ON DUPLICATE KEY UPDATE name = foodmed_migrations.name;
