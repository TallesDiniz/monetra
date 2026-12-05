import { Redirect } from 'expo-router';
import { useAuth } from '../contexts/AuthContext';

export default function IndexRoute() {
  const { isAuthenticated, isHydrating } = useAuth();

  if (isHydrating) {
    return null;
  }

  return <Redirect href={isAuthenticated ? '/(tabs)' : '/(auth)/login'} />;
}
