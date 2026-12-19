-- Optional: Run once in Supabase SQL Editor to clean seed data typos & sync sequences
UPDATE public.screening SET end_time = '22:12:00' WHERE screening_id = 30 AND end_time = '10:12:00';
UPDATE public.customer SET gender = 'female' WHERE customer_id = 108 AND gender = 'male';
UPDATE public.clerk SET clerk_name = TRIM(E'\r\n ' FROM clerk_name), clerk_gender = TRIM(E'\r\n ' FROM clerk_gender), clerk_address = TRIM(E'\r\n ' FROM clerk_address);
UPDATE public.seat SET seat_class = TRIM(E'\r\n ' FROM seat_class);

-- Sync identity sequences
SELECT setval(pg_get_serial_sequence('public.movie', 'movie_id'), COALESCE((SELECT MAX(movie_id) FROM public.movie), 1));
SELECT setval(pg_get_serial_sequence('public.customer', 'customer_id'), COALESCE((SELECT MAX(customer_id) FROM public.customer), 1));
SELECT setval(pg_get_serial_sequence('public.booking', 'booking_id'), COALESCE((SELECT MAX(booking_id) FROM public.booking), 1));
SELECT setval(pg_get_serial_sequence('public.ticket', 'ticket_id'), COALESCE((SELECT MAX(ticket_id) FROM public.ticket), 1));
SELECT setval(pg_get_serial_sequence('public.screening', 'screening_id'), COALESCE((SELECT MAX(screening_id) FROM public.screening), 1));
SELECT setval(pg_get_serial_sequence('public.snack', 'snack_id'), COALESCE((SELECT MAX(snack_id) FROM public.snack), 1));
SELECT setval(pg_get_serial_sequence('public.clerk', 'clerk_id'), COALESCE((SELECT MAX(clerk_id) FROM public.clerk), 1));
SELECT setval(pg_get_serial_sequence('public.seat', 'seat_id'), COALESCE((SELECT MAX(seat_id) FROM public.seat), 1));
