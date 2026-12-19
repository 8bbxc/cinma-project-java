-- Run this once in Supabase SQL Editor to sync auto-increment sequences with existing data
SELECT setval(pg_get_serial_sequence('public.movie', 'movie_id'), COALESCE((SELECT MAX(movie_id) FROM public.movie), 1));
SELECT setval(pg_get_serial_sequence('public.customer', 'customer_id'), COALESCE((SELECT MAX(customer_id) FROM public.customer), 1));
SELECT setval(pg_get_serial_sequence('public.booking', 'booking_id'), COALESCE((SELECT MAX(booking_id) FROM public.booking), 1));
SELECT setval(pg_get_serial_sequence('public.ticket', 'ticket_id'), COALESCE((SELECT MAX(ticket_id) FROM public.ticket), 1));
SELECT setval(pg_get_serial_sequence('public.screening', 'screening_id'), COALESCE((SELECT MAX(screening_id) FROM public.screening), 1));
SELECT setval(pg_get_serial_sequence('public.snack', 'snack_id'), COALESCE((SELECT MAX(snack_id) FROM public.snack), 1));
SELECT setval(pg_get_serial_sequence('public.clerk', 'clerk_id'), COALESCE((SELECT MAX(clerk_id) FROM public.clerk), 1));
