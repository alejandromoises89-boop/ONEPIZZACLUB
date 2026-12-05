// Configuración de base de datos online (Supabase PostgreSQL REST) — SIN FIREBASE.
// Proyecto conectado: Pizza Club (hfuaojmtvyybqsesbeom)
// 1) Ejecutá el archivo supabase_schema.sql en el SQL Editor de tu proyecto Supabase.
// 2) URL base del proyecto (sin /rest/v1/) y Publishable Key pública:
window.PIZZA_CLUB_DB_CONFIG = {
  url: "https://hfuaojmtvyybqsesbeom.supabase.co",
  anonKey: "sb_publishable_0eD-keTEh1f-q5UOBLn3rg_DIrQRKSg",
  vapidPublicKey: ""
};

// Hash SHA-256 de ADMIN_PIN (.env / GitHub Secret ADMIN_PIN) para login seguro en admin.html sin exponer el PIN en texto plano.
window.PIZZA_CLUB_ADMIN_CONFIG = {
  pinSha256: "158a323a7ba44870f23d96f1516dd70aa48e9a72db4ebb026b0a89e212a208ab"
};
