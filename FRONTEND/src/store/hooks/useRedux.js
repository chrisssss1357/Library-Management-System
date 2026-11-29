import { useDispatch, useSelector } from 'react-redux';


export const useAppDispatch = () => useDispatch();

export const useAppSelector = useSelector;

export const useAuth = () => {
  const auth = useAppSelector((state) => state.auth);
  return auth;
};

export const useBooks = () => {
  const books = useAppSelector((state) => state.books);
  return books;
};

export const useBookLoans = () => {
  const bookLoans = useAppSelector((state) => state.bookLoans);
  return bookLoans;
};

export const useSubscriptions = () => {
  const subscriptions = useAppSelector((state) => state.subscriptions);
  return subscriptions;
};

export const useGenres = () => {
  const genres = useAppSelector((state) => state.genres);
  return genres;
};

export const usePayments = () => {
  const payments = useAppSelector((state) => state.payments);
  return payments;
};