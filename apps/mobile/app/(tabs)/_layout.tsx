import { View } from 'react-native';
import { Tabs } from 'expo-router';
import { Ionicons } from '@expo/vector-icons';
import { DesktopSidebar } from '../../components/DesktopSidebar';
import { useResponsiveLayout } from '../../hooks/useResponsiveLayout';

const ACTIVE_COLOR = '#0A0A0A';
const INACTIVE_COLOR = '#9CA3AF';

export default function TabsLayout() {
  const { isDesktop } = useResponsiveLayout();

  return (
    <View
      style={{
        flex: 1,
        minHeight: 0,
        flexDirection: isDesktop ? 'row' : 'column',
      }}
      className="bg-brand-black"
    >
      {isDesktop ? <DesktopSidebar /> : null}
      <View style={{ flex: 1, minHeight: 0 }}>
        <Tabs
          screenOptions={{
            headerShown: false,
            tabBarActiveTintColor: ACTIVE_COLOR,
            tabBarInactiveTintColor: INACTIVE_COLOR,
            tabBarLabelPosition: 'below-icon',
            tabBarStyle: isDesktop
              ? { display: 'none' }
              : {
                  position: 'absolute',
                  left: 16,
                  right: 16,
                  bottom: 14,
                  backgroundColor: '#FFFFFF',
                  borderTopWidth: 0,
                  borderWidth: 1,
                  borderColor: '#E5E5E5',
                  borderRadius: 28,
                  height: 68,
                  paddingBottom: 6,
                  paddingTop: 6,
                  paddingHorizontal: 6,
                  shadowColor: '#000000',
                  shadowOpacity: 0.08,
                  shadowRadius: 12,
                  shadowOffset: { width: 0, height: 4 },
                  elevation: 6,
                },
        tabBarItemStyle: {
          height: 54,
          paddingVertical: 0,
          paddingHorizontal: 2,
          justifyContent: 'center',
        },
        tabBarIconStyle: {
          height: 22,
          marginBottom: 2,
        },
        tabBarLabelStyle: {
          fontFamily: 'Poppins_500Medium',
          fontSize: 11,
          lineHeight: 15,
          paddingBottom: 1,
        },
      }}
    >
      <Tabs.Screen
        name="index"
        options={{
          title: 'Início',
          tabBarIcon: ({ focused }) => (
            <Ionicons
              name={focused ? 'home' : 'home-outline'}
              size={20}
              color={focused ? ACTIVE_COLOR : INACTIVE_COLOR}
            />
          ),
        }}
      />
      <Tabs.Screen
        name="analytics"
        options={{
          title: 'Análises',
          tabBarIcon: ({ focused }) => (
            <Ionicons
              name={focused ? 'bar-chart' : 'bar-chart-outline'}
              size={20}
              color={focused ? ACTIVE_COLOR : INACTIVE_COLOR}
            />
          ),
        }}
      />
      <Tabs.Screen
        name="transactions"
        options={{
          title: 'Transações',
          tabBarIcon: ({ focused }) => (
            <Ionicons
              name={focused ? 'swap-horizontal' : 'swap-horizontal-outline'}
              size={20}
              color={focused ? ACTIVE_COLOR : INACTIVE_COLOR}
            />
          ),
        }}
      />
      <Tabs.Screen
        name="cards"
        options={{
          title: 'Cartões',
          tabBarIcon: ({ focused }) => (
            <Ionicons
              name={focused ? 'card' : 'card-outline'}
              size={20}
              color={focused ? ACTIVE_COLOR : INACTIVE_COLOR}
            />
          ),
        }}
      />
      <Tabs.Screen
        name="profile"
        options={{
          title: 'Perfil',
          tabBarIcon: ({ focused }) => (
            <Ionicons
              name={focused ? 'person' : 'person-outline'}
              size={20}
              color={focused ? ACTIVE_COLOR : INACTIVE_COLOR}
            />
          ),
        }}
      />
      <Tabs.Screen
        name="goals"
        options={{
          title: 'Metas',
          tabBarItemStyle: { display: 'none' },
          tabBarButton: () => null,
        }}
      />
      <Tabs.Screen
        name="investments"
        options={{
          title: 'Investimentos',
          tabBarItemStyle: { display: 'none' },
          tabBarButton: () => null,
        }}
      />
        </Tabs>
      </View>
    </View>
  );
}
