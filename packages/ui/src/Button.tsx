import type { AnchorHTMLAttributes, ButtonHTMLAttributes, ReactNode } from 'react';
import './button.css';

/**
 * lg = 고령자 앱 (높이 90 · 글자 28), md = 보호자 앱 (높이 56 · 글자 17)
 * primary   초록 버튼                       예) 받기, 다 말했어요, 로그인, 저장
 * secondary 회색 버튼                       예) 다시 확인, 지금 보내기
 * danger    빨간 버튼                       예) 지우기
 * danger-secondary 회색 바탕 · 빨간 글자    예) 삭제
 * ghost     바탕 없이 글자만                 예) 나중에 연결할게요
 */
export type ButtonSize = 'lg' | 'md';
export type ButtonVariant = 'primary' | 'secondary' | 'danger' | 'danger-secondary' | 'ghost';

interface CommonProps {
  size?: ButtonSize;
  variant?: ButtonVariant;
  /** 글자 앞에 붙는 아이콘. 예) <Icon name="check" size={32} /> */
  icon?: ReactNode;
  /** 가로를 꽉 채울지 (기본 true). 두 버튼을 나란히 둘 때 false */
  block?: boolean;
  children: ReactNode;
}

type Look = Pick<CommonProps, 'size' | 'variant' | 'block'>;

function classes({ size = 'md', variant = 'primary', block = true }: Look, extra?: string) {
  return ['ui-btn', `ui-btn--${size}`, `ui-btn--${variant}`, block && 'ui-btn--block', extra]
    .filter(Boolean)
    .join(' ');
}

export type ButtonProps = CommonProps & Omit<ButtonHTMLAttributes<HTMLButtonElement>, 'children'>;

export function Button({ size, variant, icon, block, children, className, type = 'button', ...rest }: ButtonProps) {
  return (
    <button type={type} className={classes({ size, variant, block }, className)} {...rest}>
      {icon}
      {children}
    </button>
  );
}

export type ButtonLinkProps = CommonProps &
  Omit<AnchorHTMLAttributes<HTMLAnchorElement>, 'children'> & { href: string };

/** 버튼처럼 보이는 링크. 예) 전화 걸기 tel:, 다른 화면으로 이동 */
export function ButtonLink({ size, variant, icon, block, children, className, ...rest }: ButtonLinkProps) {
  return (
    <a className={classes({ size, variant, block }, className)} {...rest}>
      {icon}
      {children}
    </a>
  );
}
