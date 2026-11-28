// 아래 탭 (목업 G-09 · G-13). 기록 · 알림 탭은 이력 · 알림 화면이 생기면 넣는다(#104 · #103).
import { Icon, type IconName } from '@anbu/ui';
import { NavLink } from 'react-router';

const TABS: { to: string; label: string; icon: IconName; activeIcon: IconName }[] = [
  { to: '/home', label: '오늘', icon: 'house', activeIcon: 'house-fill' },
  { to: '/settings', label: '설정', icon: 'gear-six', activeIcon: 'gear-six-fill' },
];

export function TabBar() {
  return (
    <nav className="tab-bar" aria-label="화면 이동">
      {TABS.map((t) => (
        <NavLink key={t.to} to={t.to} replace className="tab">
          {({ isActive }) => (
            <>
              <Icon name={isActive ? t.activeIcon : t.icon} size={24} />
              {t.label}
            </>
          )}
        </NavLink>
      ))}
    </nav>
  );
}
