import { Pressable, SafeAreaView, ScrollView, Text, View } from 'react-native';
import { useRouter } from 'expo-router';
import { StatusBar } from 'expo-status-bar';
import { Ionicons } from '@expo/vector-icons';
import { useAuth } from '../../contexts/AuthContext';
import { useResponsiveLayout } from '../../hooks/useResponsiveLayout';

function getInitials(name: string | undefined): string {
  if (!name) {
    return 'U';
  }
  const parts = name.trim().split(/\s+/).filter(Boolean);
  if (parts.length === 0) {
    return 'U';
  }
  if (parts.length === 1) {
    return parts[0].slice(0, 2).toUpperCase();
  }
  return `${parts[0][0]}${parts[parts.length - 1][0]}`.toUpperCase();
}

export default function ProfileScreen() {
  const { user, signOut } = useAuth();
  const router = useRouter();
  const { isDesktop } = useResponsiveLayout();

  const menuItems = [
    {
      title: 'Editar perfil',
      subtitle: 'Alterar nome e e-mail da conta',
      icon: 'person-outline' as const,
      onPress: () => router.push('/modals/edit-profile'),
    },
    {
      title: 'Minhas contas',
      subtitle: 'Criar, renomear e arquivar contas e carteiras',
      icon: 'wallet-outline' as const,
      onPress: () => router.push('/modals/my-accounts'),
    },
    {
      title: 'Segurança e senha',
      subtitle: 'Alterar senha da conta',
      icon: 'lock-closed-outline' as const,
      onPress: () => router.push('/modals/change-password'),
    },
  ];

  return (
    <SafeAreaView style={{ flex: 1, minHeight: 0 }} className="flex-1 min-h-0 bg-brand-black">
      <StatusBar style="light" />
      <View className="flex-1 min-h-0 bg-brand-black">
        <View className="px-6 pt-8 pb-6 bg-brand-black">
          <Text className="font-poppins-bold text-white text-2xl">Perfil</Text>

          <View className="flex-row items-center mt-5">
            <View className="w-14 h-14 rounded-2xl bg-neutral-900 border border-neutral-700 items-center justify-center mr-4">
              <Text className="font-poppins-bold text-white text-lg">
                {getInitials(user?.name)}
              </Text>
            </View>
            <View className="flex-1">
              <Text
                numberOfLines={1}
                className="font-poppins-semibold text-white text-base"
              >
                {user?.name ?? 'Usuário'}
              </Text>
              <Text
                numberOfLines={1}
                className="font-poppins text-neutral-400 text-xs mt-0.5"
              >
                {user?.email ?? ''}
              </Text>
            </View>
          </View>
        </View>

        <View className="flex-1 min-h-0 bg-brand-surface rounded-t-[32px] px-6 pt-6 overflow-hidden">
          <ScrollView
            style={{ flex: 1, minHeight: 0 }}
            className="flex-1 min-h-0"
            showsVerticalScrollIndicator={false}
            contentContainerStyle={{
              paddingBottom: isDesktop ? 40 : 120,
              maxWidth: isDesktop ? 640 : undefined,
              width: '100%',
              alignSelf: 'center',
            }}
          >
            <View className="gap-3 mb-6">
              {menuItems.map((item) => (
                <Pressable
                  key={item.title}
                  onPress={item.onPress}
                  className="flex-row items-center bg-brand-card rounded-2xl px-4 py-4 border border-brand-border active:opacity-80"
                >
                  <View className="w-11 h-11 rounded-xl bg-brand-surface border border-brand-border items-center justify-center mr-3.5">
                    <Ionicons name={item.icon} size={20} color="#0A0A0A" />
                  </View>

                  <View className="flex-1 pr-3">
                    <Text className="font-poppins-semibold text-brand-black text-sm">
                      {item.title}
                    </Text>
                    <Text className="font-poppins text-brand-muted text-xs mt-0.5">
                      {item.subtitle}
                    </Text>
                  </View>

                  <Ionicons name="chevron-forward" size={18} color="#737373" />
                </Pressable>
              ))}
            </View>

            <Pressable
              onPress={() => void signOut()}
              className="bg-brand-black rounded-full py-4 items-center justify-center active:opacity-80"
            >
              <Text className="font-poppins-semibold text-white text-sm">
                Sair da conta
              </Text>
            </Pressable>
          </ScrollView>
        </View>
      </View>
    </SafeAreaView>
  );
}
