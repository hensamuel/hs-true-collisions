package dev.hs.htc.geometry;

public final class ModelPartPolicyTest {
    public static void main(String[] args) {
        String[] excluded={"root/head/hat","root/head/hat/hat_rim","root/body/head/hat","root/head/hat_rim"};
        String[] retained={"root/head","root/head/nose","root/head/jaw","root/head/left_ear","root/head/horn","root/head/hat_like_horn","root/body","root/body/jacket","root/left_wing/wing_tip","root/neck_0","root/tail_0"};
        for(String path:excluded) if(!ModelPartPolicy.decorativeHead(path)) throw new AssertionError(path);
        for(String path:retained) if(ModelPartPolicy.decorativeHead(path)) throw new AssertionError(path);
        System.out.println("HTC: 15 regras de peças anatômicas/decorativas validadas.");
    }
}
