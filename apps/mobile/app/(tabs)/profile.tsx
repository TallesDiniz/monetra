import { StatusBar } from 'expo-status-bar';
import { Pressable, SafeAreaView, Text, View } from 'react-native';
import { useAuth } from '../../contexts/AuthContext';

export default function ProfileScreen() {
  const { user, signOut } = useAuth();

  return (
    <SafeAreaView className="flex-1 bg-brand-black">
      <StatusBar style="light" />

      <View className="px-6 pt-8 pb-6">
        <Text className="font-poppins-bold text-white text-2xl">Perfil</Text>
        <Text className="font-poppins text-neutral-400 text-sm mt-1">
          {user?.name ?? 'Usuário'}
        </Text>
        <Text className="font-poppins text-neutral-500 text-xs mt-0.5">
          {user?.email ?? ''}
        </Text>
      </View>

      <View className="flex-1 bg-brand-surface rounded-t-[32px] px-6 pt-8">
        <View className="bg-brand-card rounded-2xl p-5 border border-brand-border mb-6">
          <Text className="font-poppins-semibold text-brand-black text-base">
            Conta conectada
          </Text>
          <Text className="font-poppins text-brand-muted text-sm mt-1">
            Edição de perfil, Minhas contas e Trocar senha serão expandidos nos
            próximos épicos.
          </Text>
        </View>

        <Pressable
          onPress={() => void signOut()}
          className="bg-brand-black rounded-full py-4 items-center justify-center active:opacity-80"
        >
          <Text className="font-poppins-semibold text-white text-base">
            Sair da conta
          </Text>
        </Pressable>
      </View>
    </SafeAreaView>
  );
}
