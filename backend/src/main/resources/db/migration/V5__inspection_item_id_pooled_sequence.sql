-- Hibernate mengambil 50 id sekaligus dari sequence ini (allocationSize = 50), jadi INSERT item bisa
-- dikirim dalam satu batch JDBC. BIGSERIAL (IDENTITY) memaksa satu INSERT per baris.
-- Kolom tetap memakai sequence yang sama sebagai DEFAULT, jadi INSERT manual lewat SQL tetap jalan.
ALTER SEQUENCE inspection_item_id_seq INCREMENT BY 50;
