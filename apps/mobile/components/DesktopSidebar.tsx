import { Image, Pressable, Text, View } from 'react-native';
import { usePathname, useRouter } from 'expo-router';
import { Ionicons } from '@expo/vector-icons';
import { useAuth } from '../contexts/AuthContext';

interface SidebarItem {
  label: string;
  href:
    | '/(tabs)'
    | '/(tabs)/analytics'
    | '/(tabs)/transactions'
    | '/(tabs)/cards'
    | '/(tabs)/investments'
    | '/(tabs)/goals'
    | '/(tabs)/profile';
  matchPaths: string[];
  icon: keyof typeof Ionicons.glyphMap;
  activeIcon: keyof typeof Ionicons.glyphMap;
}

const NAV_ITEMS: SidebarItem[] = [
  {
    label: 'Início',
    href: '/(tabs)',
    matchPaths: ['/', '/index'],
    icon: 'home-outline',
    activeIcon: 'home',
  },
  {
    label: 'Análises',
    href: '/(tabs)/analytics',
    matchPaths: ['/analytics'],
    icon: 'bar-chart-outline',
    activeIcon: 'bar-chart',
  },
  {
    label: 'Transações',
    href: '/(tabs)/transactions',
    matchPaths: ['/transactions'],
    icon: 'swap-horizontal-outline',
    activeIcon: 'swap-horizontal',
  },
  {
    label: 'Cartões',
    href: '/(tabs)/cards',
    matchPaths: ['/cards'],
    icon: 'card-outline',
    activeIcon: 'card',
  },
  {
    label: 'Investimentos',
    href: '/(tabs)/investments',
    matchPaths: ['/investments'],
    icon: 'trending-up-outline',
    activeIcon: 'trending-up',
  },
  {
    label: 'Metas',
    href: '/(tabs)/goals',
    matchPaths: ['/goals'],
    icon: 'flag-outline',
    activeIcon: 'flag',
  },
  {
    label: 'Perfil',
    href: '/(tabs)/profile',
    matchPaths: ['/profile'],
    icon: 'person-outline',
    activeIcon: 'person',
  },
];

function getInitials(name: string | undefined): string {
  if (!name) {
    return 'M';
  }
  const parts = name.trim().split(/\s+/).filter(Boolean);
  if (parts.length === 0) {
    return 'M';
  }
  if (parts.length === 1) {
    return parts[0].slice(0, 2).toUpperCase();
  }
  return `${parts[0][0]}${parts[parts.length - 1][0]}`.toUpperCase();
}

export function DesktopSidebar() {
  const pathname = usePathname();
  const router = useRouter();
  const { user } = useAuth();

  const initial = getInitials(user?.name);

  return (
    <View
      style={{ width: 248 }}
      className="h-full bg-brand-black border-r border-neutral-800 px-5 py-7 justify-between"
    >
      <View>
        {/* Brand */}
        <View className="flex-row items-center gap-3 px-2 mb-7">
          <Image
            source={require('../assets/icon.png')}
            style={{ width: 34, height: 34, borderRadius: 10 }}
          />
          <View>
            <Text className="font-poppins-bold text-white text-lg leading-6">
              Monetra
            </Text>
            <Text className="font-poppins text-neutral-500 text-[11px]">
              Finanças pessoais
            </Text>
          </View>
        </View>

        {/* Primary CTA */}
        <Pressable
          onPress={() => router.push('/modals/new-transaction')}
          className="bg-white rounded-full py-3 px-4 flex-row items-center justify-center gap-2 mb-6 active:opacity-80"
        >
          <Ionicons name="add" size={18} color="#0A0A0A" />
          <Text className="font-poppins-semibold text-brand-black text-xs">
            Nova transação
          </Text>
        </Pressable>

        {/* Navigation links */}
        <View className="gap-1.5">
          {NAV_ITEMS.map((item) => {
            const active = item.matchPaths.includes(pathname);
            return (
              <Pressable
                key={item.href}
                onPress={() => router.replace(item.href)}
                className={
                  active
                    ? 'flex-row items-center gap-3 px-4 py-3 rounded-2xl bg-white'
                    : 'flex-row items-center gap-3 px-4 py-3 rounded-2xl active:bg-neutral-900'
                }
              >
                <Ionicons
                  name={active ? item.activeIcon : item.icon}
                  size={19}
                  color={active ? '#0A0A0A' : '#A3A3A3'}
                />
                <Text
                  className={
                    active
                      ? 'font-poppins-semibold text-brand-black text-sm'
                      : 'font-poppins-medium text-neutral-300 text-sm'
                  }
                >
                  {item.label}
                </Text>
              </Pressable>
            );
          })}
        </View>
      </View>

      {/* User footer */}
      <Pressable
        onPress={() => router.replace('/(tabs)/profile')}
        className="flex-row items-center gap-3 px-3 py-3 rounded-2xl bg-neutral-900 border border-neutral-800 active:opacity-80"
      >
        <View className="w-9 h-9 rounded-full bg-white items-center justify-center">
          <Text className="font-poppins-bold text-brand-black text-sm">
            {initial}
          </Text>
        </View>
        <View className="flex-1">
          <Text
            numberOfLines={1}
            className="font-poppins-semibold text-white text-xs"
          >
            {user?.name ?? 'Usuário'}
          </Text>
          <Text
            numberOfLines={1}
            className="font-poppins text-neutral-400 text-[11px]"
          >
            {user?.email ?? ''}
          </Text>
        </View>
      </Pressable>
    </View>
  );
}
