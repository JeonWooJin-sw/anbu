// 아래 탭 (목업 G-09 · G-11 · G-13). 알림 탭은 알림 목록 화면(G-12, 최종 범위)이 생기면 넣는다.
import { Icon, type IconName } from '@anbu/ui';
import { NavLink } from 'react-router';

const TABS: { to: string; label: string; icon: IconName; activeIcon: IconName }[] = [
  { to: '/home', label: '오늘', icon: 'house', activeIcon: 'house-fill' },
  { to: '/history', label: '기록', icon: 'clock-counter-clockwise', activeIcon: 'clock-counter-clockwise-fill' },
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
